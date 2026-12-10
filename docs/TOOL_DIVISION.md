# Scenario 5 – Five-member tool division

The five original textbook-exchange tools are separated into one controller and one service per tool. Replace “Person 1” through “Person 5” with the actual group members' names.

| Owner | Tool | Controller | Service | Responsibility |
|---|---|---|---|---|
| Person 1 | Tool 1 – Search Books | `BookSearchController` | `BookSearchService` | Search the catalogue by title keyword or ISBN. |
| Person 2 | Tool 2 – Suggest Price | `PriceSuggestionController` | `PriceSuggestionService` | Calculate suggested resale price and maximum asking price using the shared T1/T2 rules. |
| Person 3 | Tool 3 – Find Listings | `ListingSearchController` | `ListingSearchService` | Find listings for a book and calculate buyer total including the platform fee. |
| Person 4 | Tool 4 – Create Listing | `ListingCreationController` | `ListingCreationService` | Validate and save a listing while enforcing pricing and condition-disclosure rules. |
| Person 5 | Tool 5 – Express Interest | `InterestController` | `InterestService` | Record buyer interest, prevent duplicate interest, and keep seller contact details private. |

## Controller/service design

- A **controller** exposes one LangChain4j `@Tool` method. It receives the model's arguments and delegates to its service.
- A **service** performs the operation and data access for that tool.
- `TextbookService` remains a shared domain service for catalogue lookup, condition validation, suggested-price calculations, listing validation, and buyer-total calculations. It is intentionally shared rather than duplicated across members.
- `TextbooksModule.tools()` registers all five controllers individually with the assistant.
- The structured listing-confirmation flow calls `ListingCreationService` directly after validation and user confirmation.

## Suggested contribution workflow

Each member should take ownership of the controller, service, and tests for their assigned tool; review the shared code they depend on; and commit their own genuine changes to GitHub. Do not claim work or commits for a member who did not perform them.
