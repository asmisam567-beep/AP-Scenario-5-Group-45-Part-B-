package my.edu.taylors.ap.scenario.textbooks;

import my.edu.taylors.ap.config.GroupProfile;
import my.edu.taylors.ap.config.Scenario;
import my.edu.taylors.ap.data.JsonStore;
import my.edu.taylors.ap.scenario.common.RuleViolationException;
import my.edu.taylors.ap.trace.TraceLogger;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Clock;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class TextbooksModuleTest {

    @TempDir
    Path tempDir;

    private TextbooksModule createModule(
            TextbooksModule.ListingExtractor extractor
    ) throws Exception {

        Path dataDir = tempDir.resolve("data");
        Path runtimeDir = tempDir.resolve("runtime");
        Path traceDir = tempDir.resolve("traces");

        Files.createDirectories(dataDir);
        Files.copy(
                Path.of("scenarios/s5-textbooks/data/books.json"),
                dataDir.resolve("books.json")
        );

        GroupProfile profile = new GroupProfile(
                45,
                Scenario.TEXTBOOKS,
                Map.of(
                        "Y", 9,
                        "Z", 20,
                        "F", 500,
                        "P", 4
                ),
                "KFX4"
        );

        TraceLogger trace = new TraceLogger(
                traceDir,
                profile.watermarkId(),
                Clock.systemDefaultZone()
        );

        return new TextbooksModule(
                profile,
                dataDir,
                runtimeDir,
                null,
                trace,
                Clock.systemDefaultZone(),
                extractor
        );
    }

    private JsonStore<Listing> listingStore() {
        return JsonStore.of(
                tempDir.resolve("runtime/listings.json"),
                Listing.class
        );
    }

    @Test
    void validRequestIsPreviewedAndOnlySavedAfterCommit() throws Exception {

        TextbooksModule module = createModule(
                (text, catalogue) -> new ListingRequest(
                        "9780000000101",
                        "B",
                        "45.00",
                        "Minor cover wear."
                )
        );

        var result = module.runStructured(
                "STU-201",
                "I want to sell my Java textbook in good condition for RM45."
        );

        assertTrue(result.committable());
        assertTrue(result.summary().contains("Valid listing"));
        assertTrue(result.summary().contains("not listed yet"));

        // Previewing must not save the listing.
        assertTrue(listingStore().findAll().isEmpty());

        // Simulate the user confirming the preview.
        String commitMessage = result.commit().call();

        assertTrue(commitMessage.toLowerCase().contains("created"));
        assertEquals(1, listingStore().findAll().size());
    }

    @Test
    void prohibitedTextbookMaterialIsRejectedWithoutSaving() throws Exception {

        TextbooksModule module = createModule(
                (text, catalogue) -> new ListingRequest(
                        "9780000000101",
                        "B",
                        "45.00",
                        ""
                )
        );

        assertThrows(
                TextbookExceptions.ProhibitedItemException.class,
                () -> module.runStructured(
                        "STU-201",
                        "I am selling a photocopied textbook for RM45."
                )
        );

        assertTrue(listingStore().findAll().isEmpty());
    }

    @Test
    void ambiguousRequestWithMissingPriceIsRejected() throws Exception {

        TextbooksModule module = createModule(
                (text, catalogue) -> new ListingRequest(
                        "9780000000101",
                        "B",
                        "",
                        "Minor cover wear."
                )
        );

        RuleViolationException exception = assertThrows(
                RuleViolationException.class,
                () -> module.runStructured(
                        "STU-201",
                        "I want to sell my Java textbook in good condition."
                )
        );

        assertTrue(exception.getMessage().contains("asking price is missing"));
        assertTrue(listingStore().findAll().isEmpty());
    }
}
