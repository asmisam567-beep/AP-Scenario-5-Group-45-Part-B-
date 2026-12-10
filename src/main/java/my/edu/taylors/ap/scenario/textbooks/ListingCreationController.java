package my.edu.taylors.ap.scenario.textbooks;

import dev.langchain4j.agent.tool.P;
import dev.langchain4j.agent.tool.Tool;
import dev.langchain4j.agent.tool.ToolMemoryId;
import my.edu.taylors.ap.data.DataAccessException;
import my.edu.taylors.ap.scenario.common.RuleViolationException;

/** TOOL 4 CONTROLLER – AI entry point for creating a validated listing. */
public class ListingCreationController {
    private final ListingCreationService service;

    public ListingCreationController(ListingCreationService service) {
        this.service = service;
    }

    @Tool("TOOL 4 – Create a textbook listing for the current user after validating price and condition rules. Returns the listing ID.")
    public String createListing(@ToolMemoryId String sellerId,
                                @P("ISBN-13") String isbn,
                                @P("condition grade A, B, C or D") String condition,
                                @P("asking price in ringgit, e.g. 45.00") String askingPriceRm,
                                @P("defects description; empty if none") String defects)
            throws RuleViolationException, DataAccessException {
        return service.createListing(sellerId, isbn, condition, askingPriceRm, defects);
    }
}
