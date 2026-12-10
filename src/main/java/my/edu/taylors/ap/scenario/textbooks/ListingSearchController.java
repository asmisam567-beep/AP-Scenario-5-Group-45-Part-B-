package my.edu.taylors.ap.scenario.textbooks;

import dev.langchain4j.agent.tool.P;
import dev.langchain4j.agent.tool.Tool;
import my.edu.taylors.ap.data.DataAccessException;
import my.edu.taylors.ap.scenario.common.RuleViolationException;

/** TOOL 3 CONTROLLER – AI entry point for finding seller listings. */
public class ListingSearchController {
    private final ListingSearchService service;

    public ListingSearchController(ListingSearchService service) {
        this.service = service;
    }

    @Tool("TOOL 3 – Find seller listings for a textbook ISBN, including asking price and buyer total with platform fee.")
    public String findListings(@P("ISBN-13") String isbn)
            throws RuleViolationException, DataAccessException {
        return service.findListings(isbn);
    }
}
