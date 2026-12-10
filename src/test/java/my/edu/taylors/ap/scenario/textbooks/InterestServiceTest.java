package my.edu.taylors.ap.scenario.textbooks;

import my.edu.taylors.ap.data.JsonStore;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/** Tests for TOOL 5 – Express Interest service/controller split. */
class InterestServiceTest {

    @TempDir
    Path tempDir;

    private InterestService createService() throws Exception {
        JsonStore<Listing> listings = JsonStore.of(tempDir.resolve("listings.json"), Listing.class);
        JsonStore<Interest> interests = JsonStore.of(tempDir.resolve("interests.json"), Interest.class);
        listings.append(new Listing("TX-0001", "1234567890", "SELLER-1", "", "", "B", 5600, ""));
        return new InterestService(listings, interests);
    }

    @Test
    void expressingInterestSavesRecord() throws Exception {
        InterestService service = createService();
        String result = service.expressInterest("BUYER-1", "TX-0001");
        assertTrue(result.contains("has been recorded"));
        JsonStore<Interest> interests = JsonStore.of(tempDir.resolve("interests.json"), Interest.class);
        List<Interest> saved = interests.findAll();
        assertEquals(1, saved.size());
        assertEquals("TX-0001", saved.get(0).listingId());
        assertEquals("BUYER-1", saved.get(0).buyerId());
    }

    @Test
    void expressingInterestTwiceDoesNotCreateDuplicate() throws Exception {
        InterestService service = createService();
        service.expressInterest("BUYER-1", "TX-0001");
        String secondResult = service.expressInterest("BUYER-1", "TX-0001");
        assertTrue(secondResult.contains("already expressed interest"));
        JsonStore<Interest> interests = JsonStore.of(tempDir.resolve("interests.json"), Interest.class);
        assertEquals(1, interests.findAll().size());
    }

    @Test
    void expressingInterestInUnknownListingIsRejected() throws Exception {
        InterestService service = createService();
        assertThrows(TextbookExceptions.UnknownListingException.class,
                () -> service.expressInterest("BUYER-1", "TX-9999"));
    }
}
