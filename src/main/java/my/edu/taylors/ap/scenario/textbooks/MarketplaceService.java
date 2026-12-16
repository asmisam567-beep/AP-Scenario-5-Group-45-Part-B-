package my.edu.taylors.ap.scenario.textbooks;

import my.edu.taylors.ap.data.DataAccessException;
import my.edu.taylors.ap.data.JsonStore;
import my.edu.taylors.ap.scenario.common.Money;
import my.edu.taylors.ap.scenario.common.RuleViolationException;

import java.time.Instant;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;

public class MarketplaceService {
    private final TextbookService textbooks;
    private final JsonStore<Listing> listings;
    private final JsonStore<Purchase> purchases;

    public MarketplaceService(TextbookService textbooks,
                              JsonStore<Listing> listings,
                              JsonStore<Purchase> purchases) {
        this.textbooks = textbooks;
        this.listings = listings;
        this.purchases = purchases;
    }

    public List<Book> books() {
        return textbooks.books();
    }

    public List<Listing> allListings() throws DataAccessException {
        return listings.findAll();
    }

    public List<Purchase> allPurchases() throws DataAccessException {
        return purchases.findAll();
    }

    public synchronized String updateListing(
            String userId, String listingId, String condition,
            String priceRm, String defects
    ) throws Exception {
        List<Listing> all = listings.findAll();
        int index = findListing(all, listingId);
        if (index < 0) throw new RuleViolationException("LISTING", "Listing not found.");
        Listing old = all.get(index);

        requireOwner(userId, old.sellerId());
        if (hasPendingPurchase(old.listingId())) {
            throw new RuleViolationException("PURCHASE", "This listing has a pending purchase request and cannot be edited.");
        }

        Book book = textbooks.book(old.isbn());
        long asking = TextbookService.parseRinggit(priceRm);
        textbooks.validateListing(book, condition, asking, defects);

        Listing updated = new Listing(
                old.listingId(), old.isbn(), old.sellerId(),
                old.sellerEmail(), old.sellerPhone(),
                TextbookService.normaliseCondition(condition),
                asking, defects == null ? "" : defects
        );

        all.set(index, updated);
        listings.saveAll(all);
        return "Listing " + old.listingId() + " updated successfully.";
    }

    public synchronized String removeListing(String userId, String listingId)
            throws Exception {
        List<Listing> all = listings.findAll();
        int index = findListing(all, listingId);
        if (index < 0) throw new RuleViolationException("LISTING", "Listing not found.");

        Listing listing = all.get(index);
        requireOwner(userId, listing.sellerId());

        if (hasPendingPurchase(listing.listingId())) {
            throw new RuleViolationException("PURCHASE", "Cancel or resolve the pending purchase before removing this listing.");
        }

        all.remove(index);
        listings.saveAll(all);
        return "Listing " + listing.listingId() + " removed.";
    }

    public synchronized Purchase createPurchase(String buyerId, String listingId)
            throws Exception {
        List<Listing> all = listings.findAll();
        int index = findListing(all, listingId);
        if (index < 0) throw new RuleViolationException("LISTING", "Listing not found.");

        Listing listing = all.get(index);
        if (listing.sellerId().equalsIgnoreCase(buyerId)) {
            throw new RuleViolationException("PURCHASE", "You cannot purchase your own listing.");
        }

        if (hasPendingPurchase(listingId)) {
            throw new RuleViolationException("PURCHASE", "This listing already has a pending purchase request.");
        }

        long total = textbooks.buyerTotalSen(listing.askingSen());
        long fee = total - listing.askingSen();

        List<Purchase> allPurchases = purchases.findAll();
        int next = allPurchases.stream()
                .map(Purchase::purchaseId)
                .mapToInt(id -> {
                    try { return Integer.parseInt(id.replaceAll("\\D", "")); }
                    catch (Exception ignored) { return 0; }
                })
                .max().orElse(0) + 1;

        Purchase purchase = new Purchase(
                String.format(Locale.ROOT, "PUR-%04d", next),
                listing.listingId(), buyerId, listing.sellerId(),
                listing.askingSen(), fee, total, "PENDING", Instant.now().toString()
        );

        purchases.append(purchase);
        return purchase;
    }

    public synchronized String cancelPurchase(String userId, String purchaseId)
            throws Exception {
        List<Purchase> all = purchases.findAll();
        int index = findPurchase(all, purchaseId);
        if (index < 0) throw new RuleViolationException("PURCHASE", "Purchase request not found.");

        Purchase old = all.get(index);
        if (!old.buyerId().equalsIgnoreCase(userId)) {
            throw new RuleViolationException("OWNER", "Only the buyer who created this request can cancel it.");
        }
        if (!"PENDING".equals(old.status())) {
            throw new RuleViolationException("PURCHASE", "Only pending purchase requests can be cancelled.");
        }

        all.set(index, new Purchase(
                old.purchaseId(), old.listingId(), old.buyerId(), old.sellerId(),
                old.askingSen(), old.platformFeeSen(), old.totalSen(),
                "CANCELLED", old.createdAt()
        ));
        purchases.saveAll(all);
        return "Purchase request " + old.purchaseId() + " cancelled.";
    }

    public synchronized String completePurchase(String userId, String purchaseId)
            throws Exception {
        List<Purchase> all = purchases.findAll();
        int index = findPurchase(all, purchaseId);
        if (index < 0) throw new RuleViolationException("PURCHASE", "Purchase request not found.");

        Purchase old = all.get(index);
        if (!old.buyerId().equalsIgnoreCase(userId)
                && !old.sellerId().equalsIgnoreCase(userId)) {
            throw new RuleViolationException("OWNER", "Only the buyer or seller can update this purchase.");
        }
        if (!"PENDING".equals(old.status())) {
            throw new RuleViolationException("PURCHASE", "This purchase is no longer pending.");
        }

        all.set(index, new Purchase(
                old.purchaseId(), old.listingId(), old.buyerId(), old.sellerId(),
                old.askingSen(), old.platformFeeSen(), old.totalSen(),
                "COMPLETED", old.createdAt()
        ));
        purchases.saveAll(all);
        return "Purchase request " + old.purchaseId() + " marked as completed.";
    }

    private boolean hasPendingPurchase(String listingId) throws DataAccessException {
        return purchases.findWhere(p ->
                p.listingId().equalsIgnoreCase(listingId)
                        && "PENDING".equals(p.status())
        ).size() > 0;
    }

    private static int findListing(List<Listing> all, String id) {
        for (int i = 0; i < all.size(); i++) {
            if (all.get(i).listingId().equalsIgnoreCase(id)) return i;
        }
        return -1;
    }

    private static int findPurchase(List<Purchase> all, String id) {
        for (int i = 0; i < all.size(); i++) {
            if (all.get(i).purchaseId().equalsIgnoreCase(id)) return i;
        }
        return -1;
    }

    private static void requireOwner(String userId, String sellerId)
            throws RuleViolationException {
        if (userId == null || !sellerId.equalsIgnoreCase(userId.trim())) {
            throw new RuleViolationException("OWNER", "You can only manage your own listings.");
        }
    }
}
