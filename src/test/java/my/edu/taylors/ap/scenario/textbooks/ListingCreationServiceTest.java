
package my.edu.taylors.ap.scenario.textbooks;

import my.edu.taylors.ap.data.JsonStore;
import my.edu.taylors.ap.scenario.common.RuleViolationException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;
import java.time.Clock;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class ListingCreationServiceTest {

    @TempDir
    Path tempDir;

    private ListingCreationService createService() throws Exception {

        List<Book> books = JsonStore.of(
                Path.of("scenarios/s5-textbooks/data/books.json"),
                Book.class
        ).findAll();

        TextbookService textbookService = new TextbookService(
                books,
                new TextbookRules(9, 20, 500, 4),
                Clock.systemDefaultZone()
        );

        JsonStore<Listing> listings = JsonStore.of(
                tempDir.resolve("listings.json"),
                Listing.class
        );

        return new ListingCreationService(textbookService, listings);
    }

    private JsonStore<Listing> listingStore() {
        return JsonStore.of(
                tempDir.resolve("listings.json"),
                Listing.class
        );
    }

    @Test
    void rejectsProhibitedItemsWithoutSaving() throws Exception {

        ListingCreationService service = createService();

        assertThrows(
                TextbookExceptions.ProhibitedItemException.class,
                () -> service.createListing(
                        "STU-201",
                        "9780000000101",
                        "B",
                        "45.00",
                        "This is a photocopied textbook."
                )
        );

        assertTrue(listingStore().findAll().isEmpty());
    }

    @Test
    void rejectsConditionMismatchWithoutSaving() throws Exception {

        ListingCreationService service = createService();

        assertThrows(
                TextbookExceptions.ConditionMismatchException.class,
                () -> service.createListing(
                        "STU-201",
                        "9780000000101",
                        "A",
                        "45.00",
                        "Several pages are missing."
                )
        );

        assertTrue(listingStore().findAll().isEmpty());
    }

    @Test
    void validListingIsSaved() throws Exception {

        ListingCreationService service = createService();

        String result = service.createListing(
                "STU-201",
                "9780000000101",
                "B",
                "45.00",
                "Minor cover wear."
        );

        List<Listing> saved = listingStore().findAll();

        assertEquals(1, saved.size());
        assertTrue(result.contains("created"));
        assertEquals("STU-201", saved.get(0).sellerId());
        assertEquals("B", saved.get(0).condition());
    }
}
