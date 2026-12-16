package my.edu.taylors.ap.ui;

import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.image.ImageView;
import javafx.scene.input.KeyCode;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.stage.Modality;
import javafx.stage.Stage;
import javafx.stage.Window;
import my.edu.taylors.ap.scenario.textbooks.Book;
import my.edu.taylors.ap.scenario.textbooks.Listing;

public final class BookDetailsDialog {

    private BookDetailsDialog() {
    }

    public static void show(
            Window owner,
            Book book,
            Listing listing,
            Runnable purchaseAction,
            Runnable chatbotAction,
            boolean ownListing
    ) {
        Stage window = new Stage();
        window.setTitle("Textbook Details");
        window.setResizable(true);

        if (owner != null) {
            window.initOwner(owner);
            window.initModality(Modality.NONE);
        }

        VBox content = new VBox(15);
        content.setPadding(new Insets(22));
        content.setPrefWidth(460);
        content.setStyle("-fx-background-color: #F8FAFC;");

        Label heading = new Label("TEXTBOOK DETAILS");
        heading.setStyle(
                "-fx-font-size: 11px; -fx-font-weight: bold; "
                        + "-fx-text-fill: #6366F1;"
        );

        Label title = new Label(book.title());
        title.setWrapText(true);
        title.setStyle(
                "-fx-font-size: 21px; -fx-font-weight: bold; "
                        + "-fx-text-fill: #172554;"
        );

        Label edition = new Label(
                "Edition " + book.edition() + " • Published " + book.year()
        );
        edition.setStyle("-fx-text-fill: #64748B; -fx-font-size: 12px;");

        StackPane cover = new StackPane();
        cover.setPrefSize(170, 210);
        cover.setMinHeight(210);
        cover.setStyle(
                "-fx-background-color: #3730A3; "
                        + "-fx-background-radius: 12;"
        );

        Label fallback = new Label(
                "CAMPUS BOOKS\n\n" + book.title()
                        + "\n\nEDITION " + book.edition()
        );
        fallback.setWrapText(true);
        fallback.setMaxWidth(140);
        fallback.setPadding(new Insets(15));
        fallback.setStyle(
                "-fx-text-fill: white; -fx-font-weight: bold; "
                        + "-fx-font-size: 13px;"
        );
        cover.getChildren().add(fallback);

        ImageView image = new ImageView();
        image.setFitWidth(170);
        image.setFitHeight(210);
        image.setPreserveRatio(true);
        image.setVisible(false);
        cover.getChildren().add(image);

        HBox bookHeader = new HBox(
                18, cover, new VBox(8, title, edition)
        );
        bookHeader.setAlignment(Pos.CENTER_LEFT);
        HBox.setHgrow(bookHeader.getChildren().get(1), Priority.ALWAYS);

        Label isbn = detailLine("ISBN", book.isbn());
        Label condition = detailLine(
                "Condition", "Grade " + listing.condition()
        );
        Label seller = detailLine("Seller ID", listing.sellerId());
        Label defects = detailLine(
                "Reported defects",
                listing.defects() == null || listing.defects().isBlank()
                        ? "None reported"
                        : listing.defects()
        );

        long fee = Math.round(listing.askingSen() * 0.04);
        long total = listing.askingSen() + fee;

        VBox priceBox = new VBox(9);
        priceBox.setPadding(new Insets(15));
        priceBox.setStyle(
                "-fx-background-color: white; "
                        + "-fx-background-radius: 12; "
                        + "-fx-border-color: #E2E8F0; "
                        + "-fx-border-radius: 12;"
        );

        Label priceHeading = new Label("PRICE BREAKDOWN");
        priceHeading.setStyle(
                "-fx-font-size: 11px; -fx-font-weight: bold; "
                        + "-fx-text-fill: #64748B;"
        );

        Label asking = detailLine(
                "Asking price", rm(listing.askingSen())
        );
        Label platformFee = detailLine(
                "Platform fee (4%)", rm(fee)
        );

        Label totalLabel = new Label("Total: " + rm(total));
        totalLabel.setStyle(
                "-fx-font-size: 19px; -fx-font-weight: bold; "
                        + "-fx-text-fill: #172554;"
        );

        priceBox.getChildren().addAll(
                priceHeading, asking, platformFee, totalLabel
        );

        Button chatbot = new Button("Ask chatbot");
        chatbot.setMaxWidth(Double.MAX_VALUE);
        chatbot.setStyle(
                "-fx-background-color: #EEF2FF; "
                        + "-fx-text-fill: #4338A8; "
                        + "-fx-font-weight: bold; "
                        + "-fx-background-radius: 9; "
                        + "-fx-padding: 11;"
        );
        chatbot.setOnAction(e -> {
            window.close();
            chatbotAction.run();
        });

        Button purchase = new Button(
                ownListing ? "Your listing" : "Request purchase"
        );
        purchase.setMaxWidth(Double.MAX_VALUE);
        purchase.setDisable(ownListing);
        purchase.setStyle(
                "-fx-background-color: #4338CA; "
                        + "-fx-text-fill: white; "
                        + "-fx-font-weight: bold; "
                        + "-fx-background-radius: 9; "
                        + "-fx-padding: 11;"
        );
        purchase.setOnAction(e -> {
            window.close();
            purchaseAction.run();
        });

        Button close = new Button("Close");
        close.setMaxWidth(Double.MAX_VALUE);
        close.setStyle(
                "-fx-background-color: #E2E8F0; "
                        + "-fx-text-fill: #334155; "
                        + "-fx-font-weight: bold; "
                        + "-fx-background-radius: 9; "
                        + "-fx-padding: 11;"
        );
        close.setOnAction(e -> window.close());

        content.getChildren().addAll(
                heading,
                bookHeader,
                isbn,
                condition,
                seller,
                defects,
                priceBox,
                chatbot,
                purchase,
                close
        );

        Scene scene = new Scene(content, 510, 680);
        scene.setOnKeyPressed(event -> {
            if (event.getCode() == KeyCode.ESCAPE) {
                window.close();
            }
        });

        window.setScene(scene);
        window.setOnCloseRequest(event -> window.hide());
        window.show();
    }

    private static Label detailLine(String label, String value) {
        Label result = new Label(label + ": " + value);
        result.setWrapText(true);
        result.setStyle(
                "-fx-font-size: 12px; -fx-text-fill: #334155;"
        );
        return result;
    }

    private static String rm(long sen) {
        return String.format("RM %.2f", sen / 100.0);
    }
}
