package my.edu.taylors.ap.ui;

import dev.langchain4j.guardrail.InputGuardrailException;
import dev.langchain4j.guardrail.OutputGuardrailException;
import javafx.application.Platform;
import javafx.concurrent.Task;
import my.edu.taylors.ap.AgentRuntime;
import my.edu.taylors.ap.scenario.common.RuleViolationException;
import my.edu.taylors.ap.ui.ConversationModel.Role;

import java.net.ConnectException;
import java.net.http.HttpTimeoutException;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.function.Consumer;
import java.util.function.Predicate;

public class ChatController {

    private final ConversationModel model;
    private final AgentRuntime runtime;

    private final ExecutorService worker = Executors.newSingleThreadExecutor(r -> {
        Thread t = new Thread(r, "agent-worker");
        t.setDaemon(true);
        return t;
    });

    private Predicate<String> confirmer = summary -> false;
    private Runnable afterEachCall = () -> { };
    private Task<?> current;

    public ChatController(ConversationModel model, AgentRuntime runtime) {
        this.model = model;
        this.runtime = runtime;

        runtime.trace().addObserver(
                line -> Platform.runLater(() -> model.addTrace(line))
        );
    }

    public List<Path> dataFiles() {
        return runtime.module().dataFiles();
    }

    public void setConfirmer(Predicate<String> confirmer) {
        this.confirmer = confirmer;
    }

    public void setAfterEachCall(Runnable r) {
        this.afterEachCall = r;
    }

    public void onSend(String text) {
        if (text == null || text.isBlank() || model.busyProperty().get()) {
            return;
        }

        String user = model.userIdProperty().get().trim();
        model.add(Role.USER, text);

        run(
                () -> runtime.assistant().chat(user, text),
                reply -> model.add(Role.AGENT, reply)
        );
    }

    public void onStructured(String text) {
        if (text == null || text.isBlank() || model.busyProperty().get()) {
            return;
        }

        String user = model.userIdProperty().get().trim();

        model.add(
                Role.USER,
                "[" + runtime.module().structuredActionLabel() + "] " + text
        );

        run(() -> runtime.module().runStructured(user, text), result -> {
            model.add(Role.SYSTEM, result.summary());

            if (result.committable()) {
                boolean yes = confirmer.test(result.summary());

                runtime.trace().log(
                        "structured.confirm",
                        Map.of("user", user, "confirmed", yes)
                );

                if (yes) {
                    run(result.commit(), done -> model.add(Role.SYSTEM, done));
                } else {
                    model.add(Role.SYSTEM, "Not committed.");
                }
            }
        });
    }

    public void onClearMemory() {
        String user = model.userIdProperty().get().trim();

        runtime.memoryStore().deleteMessages(user);
        runtime.trace().log(
                "memory",
                Map.of("event", "cleared", "user", user)
        );

        model.add(Role.SYSTEM, "Memory cleared for " + user + ".");
    }

    public void onCancel() {
        Task<?> task = current;

        if (task != null && task.isRunning()) {
            task.cancel(true);
        }
    }

    private <T> void run(Callable<T> work, Consumer<T> onSuccess) {
        Task<T> task = new Task<>() {
            @Override
            protected T call() throws Exception {
                return work.call();
            }
        };

        current = task;
        model.busyProperty().set(true);

        task.setOnSucceeded(e -> {
            if (current != task) {
                return;
            }

            model.busyProperty().set(false);
            current = null;

            onSuccess.accept(task.getValue());
            afterEachCall.run();
        });

        task.setOnFailed(e -> {
            if (current != task) {
                return;
            }

            model.busyProperty().set(false);
            current = null;

            Throwable error = task.getException();

            runtime.trace().log(
                    "error",
                    Map.of(
                            "where", "ui",
                            "error", String.valueOf(error)
                    )
            );

            model.add(Role.ERROR, explain(error));
            afterEachCall.run();
        });

        task.setOnCancelled(e -> {
            if (current != task) {
                return;
            }

            model.busyProperty().set(false);
            current = null;

            runtime.trace().log(
                    "cancelled",
                    Map.of("by", "user")
            );

            model.add(
                    Role.SYSTEM,
                    "Cancelled. The result of this request will be ignored."
            );

            afterEachCall.run();
        });

        worker.submit(task);
    }

    static String explain(Throwable error) {
        if (error instanceof InputGuardrailException) {
            return "Blocked by input guardrail: " + error.getMessage();
        }

        if (error instanceof OutputGuardrailException) {
            return "The agent's answer failed a safety check and was withheld. Please rephrase your question.";
        }

        for (Throwable t = error; t != null; t = t.getCause()) {
            if (t instanceof RuleViolationException rv) {
                return "House rule " + rv.ruleId() + ": " + rv.getMessage();
            }

            if (t instanceof ConnectException) {
                return "Cannot reach the model server. Is Ollama / LM Studio running? (" + t.getMessage() + ")";
            }

            if (t instanceof HttpTimeoutException) {
                return "The model took too long to answer. Try a smaller model or raise llm.timeoutSeconds.";
            }

            if (t.getCause() == t) {
                break;
            }
        }

        return "Something went wrong: "
                + error.getClass().getSimpleName()
                + " - "
                + error.getMessage();
    }

    public void shutdown() {
        worker.shutdownNow();
    }
}
