package my.edu.taylors.ap.scenario.textbooks;

import my.edu.taylors.ap.data.DataAccessException;
import my.edu.taylors.ap.data.JsonStore;
import my.edu.taylors.ap.scenario.common.RuleViolationException;
import my.edu.taylors.ap.scenario.textbooks.TextbookExceptions.UnknownListingException;

import java.util.Objects;

/** TOOL 5 SERVICE – records buyer interest without disclosing seller contact details. */
public class InterestService {
    private final JsonStore<Listing> listings;
    private final JsonStore<Interest> interests;

    public InterestService(JsonStore<Listing> listings, JsonStore<Interest> interests) {
        this.listings = listings;
        this.interests = interests;
    }

    public String expressInterest(String buyerId, String listingId) throws RuleViolationException, DataAccessException {
        Listing listing = listings.findWhere(x -> x.listingId().equalsIgnoreCase(listingId))
                .stream().findFirst().orElseThrow(() -> new UnknownListingException(listingId));
        boolean exists = interests.findWhere(i -> i.listingId().equalsIgnoreCase(listing.listingId())
                && Objects.equals(i.buyerId(), buyerId)).stream().findAny().isPresent();
        if (exists) {
            return "You have already expressed interest in " + listing.listingId()
                    + ". Your interest is recorded on the platform.";
        }
        interests.append(new Interest(listing.listingId(), buyerId));
        return "Your interest in " + listing.listingId()
                + " has been recorded. Arrange any meet-up through the platform.";
    }
}
