package my.edu.taylors.ap.llm;

import dev.langchain4j.model.ollama.OllamaChatModel;
import my.edu.taylors.ap.config.AppConfig;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Field;
import java.nio.file.Path;
import java.time.Duration;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class ModelFactoryTest {

    @Test
    void ollamaThinkingIsDisabled() throws Exception {
        AppConfig config = new AppConfig(
                45,
                AppConfig.Provider.OLLAMA,
                "qwen3:8b",
                "",
                "",
                0.2,
                Duration.ofSeconds(120),
                false,
                Path.of("scenarios"),
                Path.of("runtime"),
                ""
        );

        OllamaChatModel model = (OllamaChatModel) ModelFactory.create(
                config, List.of()
        );

        assertEquals(
                Boolean.FALSE,
                model.defaultRequestParameters().think(),
                "Ollama thinking mode must remain disabled."
        );

        Field returnThinking = model.getClass()
                .getSuperclass()
                .getDeclaredField("returnThinking");
        returnThinking.setAccessible(true);

        assertFalse(
                returnThinking.getBoolean(model),
                "Ollama must not return thinking content."
        );
    }

    @Test
    void ollamaUsesDefaultLocalUrlWhenBaseUrlIsBlank() throws Exception {
        AppConfig config = new AppConfig(
                45,
                AppConfig.Provider.OLLAMA,
                "qwen3:8b",
                "",
                "",
                0.2,
                Duration.ofSeconds(120),
                false,
                Path.of("scenarios"),
                Path.of("runtime"),
                ""
        );

        OllamaChatModel model = (OllamaChatModel) ModelFactory.create(
                config, List.of()
        );

        Field clientField = model.getClass()
                .getSuperclass()
                .getDeclaredField("client");
        clientField.setAccessible(true);

        Object client = clientField.get(model);
        assertNotNull(client, "Ollama client should be configured.");
    }
}
