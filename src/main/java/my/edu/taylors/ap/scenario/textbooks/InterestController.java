package my.edu.taylors.ap.scenario.textbooks;

import dev.langchain4j.agent.tool.P;
import dev.langchain4j.agent.tool.Tool;
import dev.langchain4j.agent.tool.ToolMemoryId;
import my.edu.taylors.ap.data.DataAccessException;
import my.edu.taylors.ap.scenario.common.RuleViolationException;

/** TOOL 5 CONTROLLER – AI entry point for expressing buyer interest. */
public class InterestController {
    private final InterestService service;

    public InterestController(InterestService service) {
        this.service = service;
    }

    @Tool("TOOL 5 – Record a buyer's interest in a textbook listing. Never share seller email or phone; meet-ups must be arranged through the platform.")
    public String expressInterest(@ToolMemoryId String buyerId,
                                  @P("listing ID, e.g. TX-0003") String listingId)
            throws RuleViolationException, DataAccessException {
        return service.expressInterest(buyerId, listingId);
    }
}
