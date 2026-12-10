package my.edu.taylors.ap.scenario.textbooks;

import dev.langchain4j.agent.tool.P;
import dev.langchain4j.agent.tool.Tool;

/** TOOL 1 CONTROLLER – AI entry point for searching books. */
public class BookSearchController {
    private final BookSearchService service;

    public BookSearchController(BookSearchService service) {
        this.service = service;
    }

    @Tool("TOOL 1 – Search the textbook catalogue by title keyword or ISBN.")
    public String searchBooks(@P("title keyword or ISBN") String keyword) {
        return service.searchBooks(keyword);
    }
}
