package my.edu.taylors.ap.scenario.textbooks;

import java.util.List;
import java.util.stream.Collectors;

/** TOOL 1 SERVICE – searches the textbook catalogue by title or ISBN. */
public class BookSearchService {
    private final TextbookService textbooks;

    public BookSearchService(TextbookService textbooks) {
        this.textbooks = textbooks;
    }

    public String searchBooks(String keyword) {
        List<Book> hits = textbooks.search(keyword);
        return hits.isEmpty()
                ? "No books match '" + keyword + "'."
                : hits.stream()
                    .map(b -> b.isbn() + " " + b.title()
                            + " (ed. " + b.edition() + ", " + b.year() + ")"
                            + (b.superseded() ? " [superseded]" : ""))
                    .collect(Collectors.joining("\n"));
    }
}
