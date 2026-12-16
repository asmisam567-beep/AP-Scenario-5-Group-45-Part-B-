package my.edu.taylors.ap.scenario.textbooks;

import dev.langchain4j.guardrail.InputGuardrail;
import dev.langchain4j.guardrail.OutputGuardrail;
import dev.langchain4j.model.chat.ChatModel;
import dev.langchain4j.service.AiServices;
import dev.langchain4j.service.UserMessage;
import dev.langchain4j.service.V;
import my.edu.taylors.ap.config.GroupProfile;
import my.edu.taylors.ap.config.Scenario;
import my.edu.taylors.ap.data.DataAccessException;
import my.edu.taylors.ap.data.JsonStore;
import my.edu.taylors.ap.guardrail.ScopeInputGuardrail;
import my.edu.taylors.ap.scenario.common.Money;
import my.edu.taylors.ap.scenario.common.RuleViolationException;
import my.edu.taylors.ap.scenario.common.ScenarioModule;
import my.edu.taylors.ap.scenario.common.StructuredResult;
import my.edu.taylors.ap.trace.TraceLogger;

import java.nio.file.Path;
import java.nio.file.Files;
import java.io.IOException;
import java.util.LinkedHashSet;
import java.util.Set;
import java.util.Comparator;
import java.util.stream.Stream;
import java.time.Clock;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

public class TextbooksModule implements ScenarioModule {

    interface ListingExtractor {
        @UserMessage("""
                Extract the textbook listing from the seller's message.
                Catalogue: {{catalogue}}
                Message: {{text}}
                Do not invent missing information. Return null or an empty
                field when the seller has not supplied the required information.
                """)
        ListingRequest extract(
                @V("text") String text,
                @V("catalogue") String catalogue
        );
    }

    private final TextbookService service;
    private final BookSearchController bookSearchController;
    private final PriceSuggestionController priceSuggestionController;
    private final ListingSearchController listingSearchController;
    private final ListingCreationController listingCreationController;
    private final InterestController interestController;
    private final MarketplaceController marketplaceController;
    private final ListingCreationService listingCreationService;
    private final ListingExtractor extractor;
    private final TraceLogger trace;
    private final JsonStore<Listing> listings;
    private final JsonStore<Purchase> purchaseStore;
    private final Path dataDir;
    private final Path runtimeDir;
    private final ListingContentValidator contentValidator;
    private final MarketplaceService marketplace;

    public TextbooksModule(
            GroupProfile profile,
            Path dataDir,
            Path runtimeDir,
            ChatModel model,
            TraceLogger trace,
            Clock clock
    ) throws DataAccessException {
        this(profile, dataDir, runtimeDir, model, trace, clock, null);
    }

    TextbooksModule(
            GroupProfile profile,
            Path dataDir,
            Path runtimeDir,
            ChatModel model,
            TraceLogger trace,
            Clock clock,
            ListingExtractor testExtractor
    ) throws DataAccessException {

        this.service = new TextbookService(
                JsonStore.of(dataDir.resolve("books.json"), Book.class).findAll(),
                TextbookRules.from(profile),
                clock
        );

        this.listings = JsonStore.seeded(
                dataDir.resolve("listings.json"),
                runtimeDir.resolve("listings.json"),
                Listing.class
        );

        JsonStore<Interest> interests = JsonStore.of(
                runtimeDir.resolve("interests.json"), Interest.class
        );

        this.purchaseStore = JsonStore.of(
                runtimeDir.resolve("purchases.json"), Purchase.class
        );

        BookSearchService bookSearchService = new BookSearchService(service);
        PriceSuggestionService priceSuggestionService = new PriceSuggestionService(service);
        ListingSearchService listingSearchService =
                new ListingSearchService(service, listings);

        this.listingCreationService = new ListingCreationService(service, listings);

        InterestService interestService = new InterestService(listings, interests);

        this.marketplace = new MarketplaceService(service, listings, purchaseStore);

        this.bookSearchController = new BookSearchController(bookSearchService);
        this.priceSuggestionController = new PriceSuggestionController(priceSuggestionService);
        this.listingSearchController = new ListingSearchController(listingSearchService);
        this.listingCreationController = new ListingCreationController(listingCreationService);
        this.interestController = new InterestController(interestService);
        this.marketplaceController = new MarketplaceController(marketplace);

        this.extractor = testExtractor != null
                ? testExtractor
                : AiServices.builder(ListingExtractor.class)
                        .chatModel(model)
                        .build();

        this.trace = trace;
        this.dataDir = dataDir;
        this.runtimeDir = runtimeDir;
        this.contentValidator = new ListingContentValidator();
    }

    public MarketplaceService marketplace() {
        return marketplace;
    }

    public List<Book> books() {
        return service.books();
    }

    public String createMarketplaceListing(
            String sellerId,
            String isbn,
            String condition,
            String askingPriceRm,
            String defects
    ) throws RuleViolationException, DataAccessException {
        return listingCreationService.createListing(
                sellerId, isbn, condition, askingPriceRm, defects, defects
        );
    }

    @Override
    public Scenario scenario() {
        return Scenario.TEXTBOOKS;
    }

    @Override
    public List<Object> tools() {
        return List.of(
                bookSearchController,
                priceSuggestionController,
                listingSearchController,
                listingCreationController,
                interestController,
                marketplaceController
        );
    }

    @Override
    public List<InputGuardrail> inputGuardrails() {
        return List.of(
                new ScopeInputGuardrail(trace),
                new ProhibitedItemInputGuardrail(),
                new ConditionMismatchInputGuardrail()
        );
    }

    @Override
    public List<OutputGuardrail> outputGuardrails() {
        return List.of(new ContactPrivacyGuardrail(trace));
    }

    @Override
    public String structuredActionLabel() {
        return "Check listing";
    }

    @Override
    public String defaultUserId() {
        return "STU-201";
    }

    @Override
    public List<Path> dataFiles() {
        Set<Path> files = new LinkedHashSet<>();

        addFiles(dataDir, files);
        addFiles(runtimeDir, files);

        return files.stream()
                .filter(Files::isRegularFile)
                .sorted(Comparator.comparing(Path::toString))
                .toList();
    }

    private static void addFiles(Path directory, Set<Path> files) {
        if (directory == null || !Files.isDirectory(directory)) {
            return;
        }

        try (Stream<Path> paths = Files.walk(directory)) {
            paths.filter(Files::isRegularFile).forEach(files::add);
        } catch (IOException e) {
            throw new IllegalStateException(
                    "Unable to list data files in " + directory.toAbsolutePath(), e
            );
        }
    }

    @Override
    public StructuredResult runStructured(String userId, String userText)
            throws RuleViolationException {

        String catalogue = service.books().stream()
                .map(b -> b.isbn() + "=" + b.title() + " ed." + b.edition())
                .collect(Collectors.joining("; "));

        ListingRequest req = extractor.extract(userText, catalogue);
        trace.log("structured", Map.of("pojo", String.valueOf(req)));

        if (req == null) {
            throw new RuleViolationException(
                    "FORMAT",
                    "Could not understand the listing request. Please provide the book, condition and asking price."
            );
        }

        if (req.isbn() == null || req.isbn().isBlank()) {
            throw new RuleViolationException(
                    "FORMAT", "The book ISBN is missing. Please identify the textbook."
            );
        }

        if (req.condition() == null || req.condition().isBlank()) {
            throw new RuleViolationException(
                    "FORMAT", "The textbook condition is missing. Please provide Grade A, B, C or D."
            );
        }

        if (req.askingPriceRm() == null || req.askingPriceRm().isBlank()) {
            throw new RuleViolationException(
                    "FORMAT", "The asking price is missing. Please provide a price in RM."
            );
        }

        contentValidator.validateProhibitedItems(userText);
        contentValidator.validateProhibitedItems(req.defects());
        contentValidator.validateCondition(req.condition(), req.defects());

        Book book = service.book(req.isbn());
        long asking = TextbookService.parseRinggit(req.askingPriceRm());

        service.validateListing(book, req.condition(), asking, req.defects());

        long suggested = service.suggestedSen(book, req.condition());

        String preview =
                "Extracted: " + JsonStore.gson().toJson(req)
                + "\nValid listing. Suggested " + Money.rm(suggested)
                + ", buyer would pay "
                + Money.rm(service.buyerTotalSen(asking))
                + " (not listed yet).";

        return new StructuredResult(
                preview,
                () -> listingCreationService.createListing(
                        userId,
                        req.isbn(),
                        req.condition(),
                        req.askingPriceRm(),
                        req.defects(),
                        userText
                )
        );
    }
}
