package my.edu.taylors.ap.scenario.textbooks;

import my.edu.taylors.ap.data.DataAccessException;
import my.edu.taylors.ap.data.JsonStore;
import my.edu.taylors.ap.scenario.common.RuleViolationException;
import my.edu.taylors.ap.scenario.common.Money;

import java.util.List;
import java.util.stream.Collectors;

/** TOOL 3 SERVICE – finds existing listings and calculates buyer totals. */
public class ListingSearchService {
    private final TextbookService textbooks;
    private final JsonStore<Listing> listings;

    public ListingSearchService(TextbookService textbooks, JsonStore<Listing> listings) {
        this.textbooks = textbooks;
        this.listings = listings;
    }

    public String findListings(String isbn) throws RuleViolationException, DataAccessException {
        Book book = textbooks.book(isbn);
        List<Listing> hits = listings.findWhere(l -> l.isbn().equals(book.isbn()));
        return hits.isEmpty()
                ? "No listings for " + book.title() + "."
                : hits.stream()
                    .map(l -> l.listingId() + " grade " + l.condition()
                            + " asking " + Money.rm(l.askingSen())
                            + " -> buyer pays " + Money.rm(textbooks.buyerTotalSen(l.askingSen()))
                            + (l.defects() == null || l.defects().isBlank() ? "" : " (defects: " + l.defects() + ")"))
                    .collect(Collectors.joining("\n"));
    }
}
