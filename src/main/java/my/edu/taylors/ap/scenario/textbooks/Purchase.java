package my.edu.taylors.ap.scenario.textbooks;

public record Purchase(
        String purchaseId,
        String listingId,
        String buyerId,
        String sellerId,
        long askingSen,
        long platformFeeSen,
        long totalSen,
        String status,
        String createdAt
) { }
