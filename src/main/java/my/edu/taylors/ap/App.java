package my.edu.taylors.ap;

import javafx.application.Application;
import javafx.application.Platform;
import javafx.scene.Scene;
import javafx.scene.control.Alert;
import javafx.stage.Stage;
import my.edu.taylors.ap.config.AppConfig;
import my.edu.taylors.ap.scenario.textbooks.TextbooksModule;
import my.edu.taylors.ap.ui.ChatController;
import my.edu.taylors.ap.ui.ConversationModel;
import my.edu.taylors.ap.ui.MarketplaceDashboard;

public class App extends Application {

    private AgentRuntime runtime;
    private ChatController controller;

    @Override
    public void start(Stage stage) {
        try {
            AppConfig config = AppConfig.load();
            runtime = AgentRuntime.start(config, config.clock());
        } catch (Exception e) {
            Alert alert = new Alert(Alert.AlertType.ERROR,
                    e.getClass().getSimpleName() + ": " + e.getMessage());
            alert.setHeaderText("The agent could not start");
            alert.showAndWait();
            Platform.exit();
            return;
        }

        ConversationModel model = new ConversationModel();
        model.userIdProperty().set(runtime.module().defaultUserId());
        controller = new ChatController(model, runtime);

        TextbooksModule textbooks = (TextbooksModule) runtime.module();

        MarketplaceDashboard dashboard = new MarketplaceDashboard(
                model,
                controller,
                runtime.profile(),
                runtime.module().structuredActionLabel(),
                runtime.module().dataFiles(),
                textbooks
        );

        model.add(ConversationModel.Role.SYSTEM,
                "Connected to " + runtime.config().provider() + " / "
                        + runtime.config().modelName()
                        + ". Trace file: " + runtime.trace().currentFile());

        stage.setTitle("Campus Books - " + runtime.profile().scenario().title()
                + " - " + runtime.profile().groupCode());
        stage.setScene(new Scene(dashboard.build(), 1366, 768));
        stage.setMinWidth(1050);
        stage.setMinHeight(700);
        stage.setMaximized(true);
        stage.show();
    }

    @Override
    public void stop() throws Exception {
        if (controller != null) controller.shutdown();
        if (runtime != null) runtime.close();
    }

    public static void main(String[] args) {
        launch(args);
    }
}
