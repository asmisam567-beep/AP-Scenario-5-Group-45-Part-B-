package my.edu.taylors.ap.ui;

import javafx.collections.FXCollections;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.*;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.VBox;
import javafx.util.StringConverter;
import my.edu.taylors.ap.scenario.textbooks.Book;
import my.edu.taylors.ap.scenario.textbooks.TextbooksModule;

public final class ListingCreationDialog {

    private ListingCreationDialog() {
    }

    public static boolean show(TextbooksModule module, String sellerId) {
        Dialog<ButtonType> dialog = new Dialog<>();
        dialog.setTitle("Create textbook listing");
        dialog.setHeaderText("List a textbook on Campus Books");

        ButtonType createButton = new ButtonType(
                "Create listing",
                ButtonBar.ButtonData.OK_DONE
        );
        dialog.getDialogPane().getButtonTypes().addAll(
                createButton,
                ButtonType.CANCEL
        );

        ComboBox<Book> bookBox = new ComboBox<>(
                FXCollections.observableArrayList(module.books())
        );
        bookBox.setMaxWidth(Double.MAX_VALUE);
        bookBox.setPromptText("Choose a textbook");
        bookBox.setConverter(new StringConverter<>() {
            @Override
            public String toString(Book book) {
                return book == null ? "" :
                        book.title() + " (Edition " + book.edition()
                                + ") — " + book.isbn();
            }

            @Override
            public Book fromString(String value) {
                return null;
            }
        });

        ChoiceBox<String> conditionBox = new ChoiceBox<>(
                FXCollections.observableArrayList("A", "B", "C", "D")
        );
        conditionBox.setValue("B");

        TextField priceField = new TextField();
        priceField.setPromptText("e.g. 120.00");

        TextArea defectsField = new TextArea();
        defectsField.setPromptText(
                "Describe any damage or missing pages. Required for Grade D."
        );
        defectsField.setPrefRowCount(3);
        defectsField.setWrapText(true);

        Label note = new Label(
                "Your asking price must follow the marketplace pricing rules. "
                        + "Grade D listings require defect details."
        );
        note.setWrapText(true);
        note.setStyle("-fx-text-fill: #64748B; -fx-font-size: 11px;");

        GridPane fields = new GridPane();
        fields.setHgap(12);
        fields.setVgap(13);
        fields.setPadding(new Insets(8));

        fields.addRow(0, new Label("Textbook"), bookBox);
        fields.addRow(1, new Label("Condition"), conditionBox);
        fields.addRow(2, new Label("Asking price (RM)"), priceField);
        fields.addRow(3, new Label("Defects / notes"), defectsField);

        GridPane.setHgrow(bookBox, javafx.scene.layout.Priority.ALWAYS);
        GridPane.setHgrow(priceField, javafx.scene.layout.Priority.ALWAYS);
        GridPane.setHgrow(defectsField, javafx.scene.layout.Priority.ALWAYS);

        VBox content = new VBox(12, fields, note);
        content.setPadding(new Insets(5));
        content.setPrefWidth(520);

        dialog.getDialogPane().setContent(content);

        dialog.setResultConverter(button ->
                button == createButton ? createButton : null
        );

        while (true) {
            var result = dialog.showAndWait();

            if (result.isEmpty() || result.get() != createButton) {
                return false;
            }

            if (bookBox.getValue() == null) {
                showError("Please choose a textbook.");
                continue;
            }

            try {
                String message = module.createMarketplaceListing(
                        sellerId,
                        bookBox.getValue().isbn(),
                        conditionBox.getValue(),
                        priceField.getText(),
                        defectsField.getText()
                );

                Alert success = new Alert(Alert.AlertType.INFORMATION);
                success.setTitle("Listing created");
                success.setHeaderText("Your textbook is now listed!");
                success.setContentText(message);
                success.showAndWait();
                return true;

            } catch (Exception ex) {
                showError(ex.getMessage() == null
                        ? "The listing could not be created."
                        : ex.getMessage());
            }
        }
    }

    private static void showError(String message) {
        Alert alert = new Alert(Alert.AlertType.ERROR);
        alert.setTitle("Unable to create listing");
        alert.setHeaderText("Please check your listing details.");
        alert.setContentText(message);
        alert.showAndWait();
    }
}
