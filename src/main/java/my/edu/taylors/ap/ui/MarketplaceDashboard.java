package my.edu.taylors.ap.ui;

import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Parent;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import javafx.scene.text.Font;
import my.edu.taylors.ap.config.GroupProfile;
import my.edu.taylors.ap.scenario.textbooks.*;

import java.nio.file.Path;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;

public class MarketplaceDashboard {

    private final ConversationModel model;
    private final ChatController controller;
    private final GroupProfile profile;
    private final String structuredLabel;
    private final List<Path> dataFiles;
    private final TextbooksModule module;
    private final MarketplaceService marketplace;
    private TabPane tabs;
    private Tab assistantTab;

    private final VBox bookGrid = new VBox(0);
    private final VBox myListingsBox = new VBox(12);
    private final VBox purchasesBox = new VBox(12);

    private final TextField searchField = new TextField();
    private final ChoiceBox<String> conditionFilter = new ChoiceBox<>();
    private final ComboBox<String> sortBox = new ComboBox<>();
    private final Label resultsCount = new Label();

    private final String background = "#F4F6FC";
    private final String navy = "#172554";
    private final String purple = "#6655D9";

    public MarketplaceDashboard(
            ConversationModel model,
            ChatController controller,
            GroupProfile profile,
            String structuredLabel,
            List<Path> dataFiles,
            TextbooksModule module
    ) {
        this.model = model;
        this.controller = controller;
        this.profile = profile;
        this.structuredLabel = structuredLabel;
        this.dataFiles = dataFiles;
        this.module = module;
        this.marketplace = module.marketplace();
    }

    public Parent build() {
        BorderPane root = new BorderPane();
        root.setStyle("-fx-background-color: " + background + ";");

        VBox header = new VBox(7);
        header.setPadding(new Insets(22, 30, 22, 30));
        header.setStyle(
                "-fx-background-color: linear-gradient(to right, #172554, #4338A8);"
        );

        Label brand = new Label("CAMPUS BOOKS  /  STUDENT MARKETPLACE");
        brand.setStyle(
                "-fx-text-fill: #C7D2FE; -fx-font-size: 11px; -fx-font-weight: bold;"
        );

        Label heading = new Label("Find your next textbook.");
        heading.setStyle(
                "-fx-text-fill: white; -fx-font-size: 27px; -fx-font-weight: bold;"
        );

        Label subtitle = new Label(
                "Buy and sell affordable textbooks within your campus community."
        );
        subtitle.setStyle("-fx-text-fill: #E0E7FF; -fx-font-size: 13px;");

        Label user = new Label("Signed in as " + currentUser());
        user.setStyle("-fx-text-fill: white; -fx-font-size: 12px;");

        header.getChildren().addAll(brand, heading, subtitle, user);
        root.setTop(header);

        tabs = new TabPane();
        tabs.setTabClosingPolicy(TabPane.TabClosingPolicy.UNAVAILABLE);
        tabs.setStyle("-fx-background-color: " + background + ";");

        Tab browseTab = new Tab("Marketplace", buildBrowse());
        Tab listingsTab = new Tab("My listings", buildMyListings());
        Tab purchasesTab = new Tab("My purchases", buildPurchases());
        assistantTab = new Tab(
                "Chat assistant",
                new ChatView(model, controller, profile, structuredLabel, dataFiles).build()
        );

        tabs.getTabs().addAll(
                browseTab,
                listingsTab,
                purchasesTab,
                assistantTab
        );

        tabs.getSelectionModel().selectedItemProperty().addListener(
                (obs, oldTab, newTab) -> {
                    if (newTab == listingsTab) refreshMyListings();
                    if (newTab == purchasesTab) refreshPurchases();
                    if (newTab == browseTab) refreshBooks();
                }
        );

        root.setCenter(tabs);

        refreshBooks();
        refreshMyListings();
        refreshPurchases();

        return root;
    }

    private Parent buildBrowse() {
        VBox page = pageContainer();

        HBox intro = new HBox(12);
        intro.setAlignment(Pos.CENTER_LEFT);

        VBox titles = new VBox(5);
        titles.getChildren().addAll(
                heading("Explore textbooks"),
                muted("Find the books you need at student-friendly prices.")
        );
        HBox.setHgrow(titles, Priority.ALWAYS);

        Button createListing = primaryButton("+ Create a listing");
        createListing.setOnAction(
                e -> openAssistant("Help me create a textbook listing.")
        );

        Button refresh = secondaryButton("Refresh");
        refresh.setOnAction(e -> refreshBooks());

        intro.getChildren().addAll(titles, createListing, refresh);

        searchField.setPromptText("Search by textbook title or ISBN...");
        searchField.setPrefHeight(39);
        searchField.setMaxWidth(Double.MAX_VALUE);
        searchField.textProperty().addListener(
                (obs, oldValue, newValue) -> refreshBooks()
        );

        HBox searchRow = new HBox(searchField);
        searchRow.setAlignment(Pos.CENTER_LEFT);
        HBox.setHgrow(searchField, Priority.ALWAYS);

        conditionFilter.getItems().setAll(
                "All conditions", "A", "B", "C", "D"
        );
        conditionFilter.setValue("All conditions");
        conditionFilter.setPrefWidth(155);
        conditionFilter.setStyle(
                "-fx-background-color: white; -fx-background-radius: 8;"
        );

        sortBox.getItems().setAll(
                "Recommended",
                "Price: low to high",
                "Price: high to low",
                "Title: A to Z"
        );
        sortBox.setValue("Recommended");
        sortBox.setPrefWidth(190);
        sortBox.setStyle(
                "-fx-background-color: white; -fx-background-radius: 8;"
        );

        conditionFilter.setOnAction(e -> refreshBooks());
        sortBox.setOnAction(e -> refreshBooks());

        HBox filters = new HBox(10);
        filters.setAlignment(Pos.CENTER_LEFT);
        filters.getChildren().addAll(
                muted("Condition:"),
                conditionFilter,
                muted("Sort by:"),
                sortBox
        );

        resultsCount.setStyle(
                "-fx-text-fill: #64748B; -fx-font-size: 12px; -fx-font-weight: bold;"
        );

        HBox resultRow = new HBox(resultsCount);
        resultRow.setAlignment(Pos.CENTER_LEFT);

        HBox suggestions = new HBox(9);
        suggestions.setAlignment(Pos.CENTER_LEFT);

        suggestions.getChildren().addAll(
                suggestion("Find Java books", "Find available Java textbooks."),
                suggestion("Cheapest books", "Show me the cheapest available textbooks."),
                suggestion("Condition grades", "Explain the textbook condition grades."),
                suggestion("Buying fees", "Explain how the 4% platform fee is calculated.")
        );

        bookGrid.setPadding(new Insets(5));
        bookGrid.setSpacing(0);

        ScrollPane scroll = new ScrollPane(bookGrid);
        scroll.setFitToWidth(true);
        scroll.setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
        scroll.setStyle(
                "-fx-background: transparent; -fx-background-color: transparent;"
        );
        VBox.setVgrow(scroll, Priority.ALWAYS);

        page.getChildren().addAll(
                intro,
                searchRow,
                filters,
                resultRow,
                sectionLabel("QUICK QUESTIONS"),
                suggestions,
                sectionLabel("AVAILABLE TEXTBOOKS"),
                marketplaceTableHeader(),
                scroll
        );

        return page;
    }

    private Parent buildMyListings() {
        VBox page = pageContainer();

        HBox top = new HBox(12);
        top.setAlignment(Pos.CENTER_LEFT);

        VBox labels = new VBox(5);
        labels.getChildren().addAll(
                heading("Manage your listings"),
                muted("Keep your textbook listings up to date.")
        );
        HBox.setHgrow(labels, Priority.ALWAYS);

        Button create = primaryButton("+ Create listing");
        create.setOnAction(e -> {
            boolean created = ListingCreationDialog.show(module, currentUser());
            if (created) {
                refreshMyListings();
                refreshBooks();
                refreshPurchases();
            }
        });

        Button refresh = secondaryButton("Refresh");
        refresh.setOnAction(e -> refreshMyListings());

        top.getChildren().addAll(create, refresh);

        myListingsBox.setPadding(new Insets(4));

        ScrollPane scroll = new ScrollPane(myListingsBox);
        scroll.setFitToWidth(true);
        scroll.setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
        scroll.setStyle(
                "-fx-background: transparent; -fx-background-color: transparent;"
        );
        VBox.setVgrow(scroll, Priority.ALWAYS);

        page.getChildren().addAll(top, scroll);
        return page;
    }

    private Parent buildPurchases() {
        VBox page = pageContainer();

        HBox top = new HBox(12);
        top.setAlignment(Pos.CENTER_LEFT);

        VBox labels = new VBox(5);
        labels.getChildren().addAll(
                heading("Purchase activity"),
                muted("Track requests you made or requests involving your listings.")
        );
        HBox.setHgrow(labels, Priority.ALWAYS);

        Button refresh = secondaryButton("Refresh");
        refresh.setOnAction(e -> refreshPurchases());

        top.getChildren().addAll(labels, refresh);

        purchasesBox.setPadding(new Insets(4));

        ScrollPane scroll = new ScrollPane(purchasesBox);
        scroll.setFitToWidth(true);
        scroll.setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
        scroll.setStyle(
                "-fx-background: transparent; -fx-background-color: transparent;"
        );
        VBox.setVgrow(scroll, Priority.ALWAYS);

        page.getChildren().addAll(top, scroll);
        return page;
    }

    private void refreshBooks() {
        bookGrid.getChildren().clear();

        try {
            List<Book> books = marketplace.books();
            List<Listing> listings = marketplace.allListings();

            String query = searchField.getText() == null
                    ? ""
                    : searchField.getText().trim().toLowerCase(Locale.ROOT);

            String selectedCondition = conditionFilter.getValue();
            if (selectedCondition == null) {
                selectedCondition = "All conditions";
            }

            if (!"All conditions".equals(selectedCondition)) {
                String condition = selectedCondition;
                listings = listings.stream()
                        .filter(l -> l.condition().equalsIgnoreCase(condition))
                        .toList();
            }

            if (!query.isEmpty()) {
                listings = listings.stream()
                        .filter(listing -> {
                            Book book = findBook(books, listing.isbn());
                            if (book == null) return false;

                            String searchable = (
                                    book.title() + " " + book.isbn()
                            ).toLowerCase(Locale.ROOT);

                            return searchable.contains(query);
                        })
                        .toList();
            }

            String sorting = sortBox.getValue();

            if ("Price: low to high".equals(sorting)) {
                listings = listings.stream()
                        .sorted(Comparator.comparingLong(Listing::askingSen))
                        .toList();
            } else if ("Price: high to low".equals(sorting)) {
                listings = listings.stream()
                        .sorted(Comparator.comparingLong(Listing::askingSen).reversed())
                        .toList();
            } else if ("Title: A to Z".equals(sorting)) {
                listings = listings.stream()
                        .sorted(Comparator.comparing(
                                l -> {
                                    Book book = findBook(books, l.isbn());
                                    return book == null ? "" : book.title();
                                },
                                String.CASE_INSENSITIVE_ORDER
                        ))
                        .toList();
            }

            resultsCount.setText(
                    listings.size() + (listings.size() == 1
                            ? " textbook listing found"
                            : " textbook listings found")
            );

            for (Listing listing : listings) {
                Book book = findBook(books, listing.isbn());
                if (book != null) {
                    bookGrid.getChildren().add(listingRow(book, listing));
                }
            }

            if (bookGrid.getChildren().isEmpty()) {
                bookGrid.getChildren().add(
                        emptyMessage(
                                query.isEmpty()
                                        ? "No textbooks match these filters."
                                        : "No matching textbooks found.",
                                "Try changing your search or selecting a different condition."
                        )
                );
            }

        } catch (Exception ex) {
            resultsCount.setText("Unable to load listings");
            bookGrid.getChildren().add(
                    emptyMessage("Could not load textbooks", ex.getMessage())
            );
        }
    }

    private GridPane marketplaceTableHeader() {
        GridPane header = new GridPane();
        header.setPadding(new Insets(12, 14, 12, 14));
        header.setStyle(
                "-fx-background-color: #E8ECF8;"
                        + "-fx-background-radius: 8 8 0 0;"
        );

        String[] headings = {
                "TEXTBOOK", "CONDITION", "SELLER",
                "ASKING PRICE", "BUYER TOTAL", "ACTIONS"
        };

        double[] widths = {36, 11, 12, 13, 13, 15};

        for (int i = 0; i < headings.length; i++) {
            ColumnConstraints column = new ColumnConstraints();
            column.setPercentWidth(widths[i]);
            column.setHgrow(Priority.ALWAYS);
            header.getColumnConstraints().add(column);

            Label label = new Label(headings[i]);
            label.setStyle(
                    "-fx-text-fill: #475569; -fx-font-size: 10px;"
                            + "-fx-font-weight: bold;"
            );
            label.setWrapText(true);
            header.add(label, i, 0);
        }

        return header;
    }

    private GridPane listingRow(Book book, Listing listing) {
        GridPane row = new GridPane();
        row.setPadding(new Insets(13, 14, 13, 14));
        row.setVgap(5);
        row.setStyle(
                "-fx-background-color: white;"
                        + "-fx-border-color: #E2E8F0;"
                        + "-fx-border-width: 0 0 1 0;"
        );

        double[] widths = {36, 11, 12, 13, 13, 15};

        for (double width : widths) {
            ColumnConstraints column = new ColumnConstraints();
            column.setPercentWidth(width);
            column.setHgrow(Priority.ALWAYS);
            row.getColumnConstraints().add(column);
        }

        VBox bookInfo = new VBox(5);

        Label title = new Label(book.title());
        title.setWrapText(true);
        title.setStyle(
                "-fx-font-size: 13px; -fx-font-weight: bold;"
                        + "-fx-text-fill: " + navy + ";"
        );

        Label isbn = muted(
                "ISBN: " + book.isbn() + "  •  Edition " + book.edition()
                        + "  •  " + book.year()
        );

        Label defects = muted(
                listing.defects() == null || listing.defects().isBlank()
                        ? "No defects reported"
                        : "Defects: " + listing.defects()
        );

        bookInfo.getChildren().addAll(title, isbn, defects);

        Label condition = new Label(listing.condition());
        condition.setStyle(
                "-fx-background-color: #EEF2FF;"
                        + "-fx-text-fill: #4338A8;"
                        + "-fx-padding: 5 9;"
                        + "-fx-background-radius: 8;"
                        + "-fx-font-weight: bold;"
        );

        Label seller = new Label(listing.sellerId());
        seller.setWrapText(true);
        seller.setStyle("-fx-text-fill: #475569; -fx-font-size: 11px;");

        long fee = Math.round(listing.askingSen() * 0.04);
        long total = listing.askingSen() + fee;

        Label price = new Label(rm(listing.askingSen()));
        price.setStyle(
                "-fx-text-fill: " + navy + ";"
                        + "-fx-font-size: 12px; -fx-font-weight: bold;"
        );

        VBox totalInfo = new VBox(3);
        Label totalPrice = new Label(rm(total));
        totalPrice.setStyle(
                "-fx-text-fill: " + navy + ";"
                        + "-fx-font-size: 12px; -fx-font-weight: bold;"
        );
        totalInfo.getChildren().addAll(totalPrice, muted("Includes 4% fee"));

        VBox actions = new VBox(6);

        Button details = secondaryButton("View details");
        details.setMaxWidth(Double.MAX_VALUE);
        details.setOnAction(e -> BookDetailsDialog.show(
                row.getScene() == null ? null : row.getScene().getWindow(),
                book,
                listing,
                () -> requestPurchase(listing),
                () -> openAssistant(
                        "Tell me about " + book.title()
                                + ", ISBN " + book.isbn()
                                + ", condition " + listing.condition()
                                + ", defects: " + listing.defects()
                                + ", asking price " + rm(listing.askingSen()) + "."
                ),
                listing.sellerId().equalsIgnoreCase(currentUser())
        ));

        Button ask = secondaryButton("Ask chatbot");
        ask.setMaxWidth(Double.MAX_VALUE);
        ask.setOnAction(e -> openAssistant(
                "Tell me about " + book.title()
                        + ", ISBN " + book.isbn()
                        + ", listed as condition " + listing.condition()
                        + " for " + rm(listing.askingSen()) + "."
        ));

        Button buy = primaryButton("Request purchase");
        buy.setMaxWidth(Double.MAX_VALUE);

        boolean ownListing =
                listing.sellerId().equalsIgnoreCase(currentUser());

        if (ownListing) {
            buy.setText("Your listing");
            buy.setDisable(true);
        } else {
            buy.setOnAction(e -> requestPurchase(listing));
        }

        actions.getChildren().addAll(details, ask, buy);

        row.add(bookInfo, 0, 0);
        row.add(condition, 1, 0);
        row.add(seller, 2, 0);
        row.add(price, 3, 0);
        row.add(totalInfo, 4, 0);
        row.add(actions, 5, 0);

        return row;
    }

    private void refreshMyListings() {
        myListingsBox.getChildren().clear();

        try {
            List<Book> books = marketplace.books();

            List<Listing> mine = marketplace.allListings().stream()
                    .filter(l -> l.sellerId().equalsIgnoreCase(currentUser()))
                    .toList();

            if (mine.isEmpty()) {
                myListingsBox.getChildren().add(
                        emptyMessage(
                                "You haven't listed any textbooks yet.",
                                "Create a listing to make your textbook available to other students."
                        )
                );

                Button ask = primaryButton("Create a listing with chatbot");
                ask.setOnAction(
                        e -> openAssistant("Help me create a textbook listing.")
                );

                myListingsBox.getChildren().add(ask);
                return;
            }

            for (Listing listing : mine) {
                Book book = findBook(books, listing.isbn());
                myListingsBox.getChildren().add(
                        manageListingCard(book, listing)
                );
            }

        } catch (Exception ex) {
            myListingsBox.getChildren().add(
                    emptyMessage("Could not load your listings", ex.getMessage())
            );
        }
    }

    private VBox manageListingCard(Book book, Listing listing) {
        VBox card = new VBox(9);
        card.setPadding(new Insets(16));
        card.setStyle(cardStyle());

        Label title = heading(book == null ? listing.isbn() : book.title());

        Label details = muted(
                listing.listingId()
                        + "  •  Condition " + listing.condition()
                        + "  •  " + rm(listing.askingSen())
        );

        Label defects = muted(
                listing.defects() == null || listing.defects().isBlank()
                        ? "No defects reported."
                        : "Defects: " + listing.defects()
        );

        HBox actions = new HBox(9);

        Button edit = secondaryButton("Edit listing");
        edit.setOnAction(e -> editListing(listing));

        Button remove = dangerButton("Remove listing");
        remove.setOnAction(e -> removeListing(listing));

        actions.getChildren().addAll(edit, remove);
        card.getChildren().addAll(title, details, defects, actions);

        return card;
    }

    private void refreshPurchases() {
        purchasesBox.getChildren().clear();

        try {
            List<Purchase> mine = marketplace.allPurchases().stream()
                    .filter(p -> p.buyerId().equalsIgnoreCase(currentUser())
                            || p.sellerId().equalsIgnoreCase(currentUser()))
                    .toList();

            if (mine.isEmpty()) {
                purchasesBox.getChildren().add(
                        emptyMessage(
                                "No purchase activity yet.",
                                "When you request a textbook or someone requests yours, it will appear here."
                        )
                );
                return;
            }

            for (Purchase purchase : mine) {
                purchasesBox.getChildren().add(purchaseCard(purchase));
            }

        } catch (Exception ex) {
            purchasesBox.getChildren().add(
                    emptyMessage("Could not load purchases", ex.getMessage())
            );
        }
    }

    private VBox purchaseCard(Purchase purchase) {
        VBox card = new VBox(9);
        card.setPadding(new Insets(16));
        card.setStyle(cardStyle());

        boolean buyer = purchase.buyerId().equalsIgnoreCase(currentUser());

        Label title = heading(
                purchase.purchaseId() + "  •  " + purchase.listingId()
        );

        Label details = muted(
                (buyer ? "You are the buyer" : "You are the seller")
                        + "  •  "
                        + (buyer
                        ? "Seller: " + purchase.sellerId()
                        : "Buyer: " + purchase.buyerId())
        );

        Label amount = new Label(
                "Total: " + rm(purchase.totalSen())
                        + "   (Book: " + rm(purchase.askingSen())
                        + " + Fee: " + rm(purchase.platformFeeSen()) + ")"
        );

        amount.setStyle(
                "-fx-font-size: 13px; -fx-font-weight: bold; -fx-text-fill: "
                        + navy + ";"
        );

        Label status = new Label(purchase.status());
        status.setStyle(
                "-fx-background-color: #EEF2FF; -fx-text-fill: #4338A8;"
                        + "-fx-padding: 5 10; -fx-background-radius: 12;"
                        + "-fx-font-weight: bold;"
        );

        HBox actions = new HBox(9);

        if ("PENDING".equalsIgnoreCase(purchase.status())) {
            if (buyer) {
                Button cancel = dangerButton("Cancel request");
                cancel.setOnAction(e -> cancelPurchase(purchase));
                actions.getChildren().add(cancel);
            }

            Button complete = primaryButton("Mark completed");
            complete.setOnAction(e -> completePurchase(purchase));
            actions.getChildren().add(complete);
        }

        card.getChildren().addAll(title, details, amount, status, actions);
        return card;
    }

    private void requestPurchase(Listing listing) {
        long fee = Math.round(listing.askingSen() * 0.04);
        long total = listing.askingSen() + fee;

        Alert confirm = new Alert(Alert.AlertType.CONFIRMATION);
        confirm.setTitle("Confirm purchase request");
        confirm.setHeaderText("Request this textbook?");
        confirm.setContentText(
                "Listing: " + listing.listingId()
                        + "\nBook price: " + rm(listing.askingSen())
                        + "\nPlatform fee (4%): " + rm(fee)
                        + "\nTotal: " + rm(total)
                        + "\n\nThis creates a pending request. It does not process a payment."
        );

        confirm.showAndWait()
                .filter(button -> button == ButtonType.OK)
                .ifPresent(button -> {
                    try {
                        Purchase purchase = marketplace.createPurchase(
                                currentUser(),
                                listing.listingId()
                        );

                        showInfo(
                                "Purchase request created",
                                "Your request " + purchase.purchaseId() + " is now pending."
                        );

                        refreshBooks();
                        refreshPurchases();

                    } catch (Exception ex) {
                        showError("Could not create purchase request", ex);
                    }
                });
    }

    private void editListing(Listing listing) {
        Dialog<ButtonType> dialog = new Dialog<>();
        dialog.setTitle("Edit textbook listing");
        dialog.setHeaderText("Update " + listing.listingId());

        ButtonType save = new ButtonType(
                "Save changes",
                ButtonBar.ButtonData.OK_DONE
        );

        dialog.getDialogPane().getButtonTypes().addAll(
                save,
                ButtonType.CANCEL
        );

        TextField condition = new TextField(listing.condition());

        TextField price = new TextField(
                String.format(
                        Locale.ROOT,
                        "%.2f",
                        listing.askingSen() / 100.0
                )
        );

        TextArea defects = new TextArea(
                listing.defects() == null ? "" : listing.defects()
        );
        defects.setPrefRowCount(3);

        GridPane fields = new GridPane();
        fields.setHgap(12);
        fields.setVgap(10);
        fields.setPadding(new Insets(15));

        fields.addRow(0, new Label("Condition (A/B/C/D)"), condition);
        fields.addRow(1, new Label("Asking price (RM)"), price);
        fields.addRow(2, new Label("Defects"), defects);

        dialog.getDialogPane().setContent(fields);

        dialog.showAndWait()
                .filter(result -> result == save)
                .ifPresent(result -> {
                    try {
                        marketplace.updateListing(
                                currentUser(),
                                listing.listingId(),
                                condition.getText(),
                                price.getText(),
                                defects.getText()
                        );

                        showInfo(
                                "Listing updated",
                                "Your changes have been saved."
                        );

                        refreshMyListings();
                        refreshBooks();

                    } catch (Exception ex) {
                        showError("Could not update listing", ex);
                    }
                });
    }

    private void removeListing(Listing listing) {
        Alert confirm = new Alert(Alert.AlertType.CONFIRMATION);
        confirm.setTitle("Remove listing");
        confirm.setHeaderText("Remove " + listing.listingId() + "?");
        confirm.setContentText(
                "This will remove the textbook from the marketplace."
        );

        confirm.showAndWait()
                .filter(button -> button == ButtonType.OK)
                .ifPresent(button -> {
                    try {
                        marketplace.removeListing(
                                currentUser(),
                                listing.listingId()
                        );

                        showInfo(
                                "Listing removed",
                                "The listing is no longer available."
                        );

                        refreshMyListings();
                        refreshBooks();

                    } catch (Exception ex) {
                        showError("Could not remove listing", ex);
                    }
                });
    }

    private void cancelPurchase(Purchase purchase) {
        Alert confirm = new Alert(
                Alert.AlertType.CONFIRMATION,
                "Cancel purchase request " + purchase.purchaseId() + "?",
                ButtonType.OK,
                ButtonType.CANCEL
        );

        confirm.setHeaderText("Cancel this request?");

        confirm.showAndWait()
                .filter(button -> button == ButtonType.OK)
                .ifPresent(button -> {
                    try {
                        marketplace.cancelPurchase(
                                currentUser(),
                                purchase.purchaseId()
                        );

                        showInfo(
                                "Request cancelled",
                                "The purchase request has been cancelled."
                        );

                        refreshPurchases();
                        refreshBooks();

                    } catch (Exception ex) {
                        showError("Could not cancel request", ex);
                    }
                });
    }

    private void completePurchase(Purchase purchase) {
        Alert confirm = new Alert(
                Alert.AlertType.CONFIRMATION,
                "Mark " + purchase.purchaseId() + " as completed?",
                ButtonType.OK,
                ButtonType.CANCEL
        );

        confirm.setHeaderText("Confirm completion");

        confirm.showAndWait()
                .filter(button -> button == ButtonType.OK)
                .ifPresent(button -> {
                    try {
                        marketplace.completePurchase(
                                currentUser(),
                                purchase.purchaseId()
                        );

                        showInfo(
                                "Purchase completed",
                                "The purchase status has been updated."
                        );

                        refreshPurchases();
                        refreshBooks();

                    } catch (Exception ex) {
                        showError("Could not complete purchase", ex);
                    }
                });
    }

    private void openAssistant(String prompt) {
        tabs.getSelectionModel().select(assistantTab);
        controller.onSend(prompt);
    }

    private Button suggestion(String label, String prompt) {
        Button button = secondaryButton(label);
        button.setOnAction(e -> openAssistant(prompt));
        return button;
    }

    private VBox pageContainer() {
        VBox page = new VBox(16);
        page.setPadding(new Insets(24, 28, 24, 28));
        page.setStyle("-fx-background-color: " + background + ";");
        return page;
    }

    private Label heading(String text) {
        Label label = new Label(text);
        label.setFont(Font.font("System", 18));
        label.setStyle(
                "-fx-font-weight: bold; -fx-text-fill: " + navy + ";"
        );
        label.setWrapText(true);
        return label;
    }

    private Label muted(String text) {
        Label label = new Label(text == null ? "" : text);
        label.setStyle(
                "-fx-text-fill: #64748B; -fx-font-size: 12px;"
        );
        label.setWrapText(true);
        return label;
    }

    private Label sectionLabel(String text) {
        Label label = new Label(text);
        label.setStyle(
                "-fx-text-fill: #64748B; -fx-font-size: 10px;"
                        + "-fx-font-weight: bold;"
        );
        return label;
    }

    private VBox emptyMessage(String title, String message) {
        VBox box = new VBox(7);
        box.setPadding(new Insets(20));
        box.setStyle(cardStyle());

        box.getChildren().addAll(
                heading(title),
                muted(message == null ? "" : message)
        );

        return box;
    }

    private String cardStyle() {
        return "-fx-background-color: white; -fx-background-radius: 14;"
                + "-fx-border-color: #E2E8F0; -fx-border-radius: 14;"
                + "-fx-effect: dropshadow(gaussian, rgba(15,23,42,0.05), 10, 0, 0, 3);";
    }

    private Button primaryButton(String text) {
        Button button = new Button(text);
        button.setStyle(
                "-fx-background-color: " + purple
                        + "; -fx-text-fill: white; -fx-font-weight: bold;"
                        + "-fx-background-radius: 9; -fx-padding: 9 14;"
        );
        return button;
    }

    private Button secondaryButton(String text) {
        Button button = new Button(text);
        button.setStyle(
                "-fx-background-color: #EEF2FF; -fx-text-fill: #4338A8;"
                        + "-fx-font-weight: bold; -fx-background-radius: 9;"
                        + "-fx-padding: 9 14;"
        );
        return button;
    }

    private Button dangerButton(String text) {
        Button button = new Button(text);
        button.setStyle(
                "-fx-background-color: #FEE2E2; -fx-text-fill: #991B1B;"
                        + "-fx-font-weight: bold; -fx-background-radius: 9;"
                        + "-fx-padding: 9 14;"
        );
        return button;
    }

    private String currentUser() {
        String value = model.userIdProperty().get();
        return value == null ? "" : value.trim();
    }

    private String rm(long sen) {
        return String.format(Locale.ROOT, "RM %.2f", sen / 100.0);
    }

    private Book findBook(List<Book> books, String isbn) {
        return books.stream()
                .filter(b -> b.isbn().equals(isbn))
                .findFirst()
                .orElse(null);
    }

    private void showInfo(String title, String message) {
        Alert alert = new Alert(
                Alert.AlertType.INFORMATION,
                message,
                ButtonType.OK
        );
        alert.setTitle(title);
        alert.setHeaderText(title);
        alert.showAndWait();
    }

    private void showError(String title, Exception ex) {
        Alert alert = new Alert(
                Alert.AlertType.ERROR,
                ex.getMessage() == null
                        ? ex.getClass().getSimpleName()
                        : ex.getMessage(),
                ButtonType.OK
        );
        alert.setTitle(title);
        alert.setHeaderText(title);
        alert.showAndWait();
    }
}
