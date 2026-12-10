package my.edu.taylors.ap.scenario.textbooks;

import my.edu.taylors.ap.data.DataAccessException;
import my.edu.taylors.ap.data.JsonStore;
import my.edu.taylors.ap.scenario.common.Money;
import my.edu.taylors.ap.scenario.common.RuleViolationException;

import java.util.List;

/** TOOL 4 SERVICE – validates and persists a new seller listing. */
public class ListingCreationService {
    private final TextbookService textbooks;
    private final JsonStore<Listing> listings;

    public ListingCreationService(TextbookService textbooks, JsonStore<Listing> listings) {
        this.textbooks = textbooks;
        this.listings = listings;
    }

    public String createListing(String sellerId, String isbn, String condition,
                                String askingPriceRm, String defects)
            throws RuleViolationException, DataAccessException {
        Book book = textbooks.book(isbn);
        long asking = TextbookService.parseRinggit(askingPriceRm);
        textbooks.validateListing(book, condition, asking, defects);
        List<Listing> all = listings.findAll();
        Listing listing = new Listing(String.format("TX-%04d", all.size() + 1),
                book.isbn(), sellerId, "", "", TextbookService.normaliseCondition(condition),
                asking, defects == null ? "" : defects);
        listings.append(listing);
        return "Listing " + listing.listingId() + " created at " + Money.rm(asking) + ".";
    }
}
