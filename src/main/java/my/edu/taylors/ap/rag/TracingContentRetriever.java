package my.edu.taylors.ap.rag;

import dev.langchain4j.rag.content.Content;
import dev.langchain4j.rag.content.ContentMetadata;
import dev.langchain4j.rag.content.retriever.ContentRetriever;
import dev.langchain4j.rag.query.Query;
import my.edu.taylors.ap.trace.TraceLogger;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Logs retrieved RAG chunks and their relevance scores,
 * while returning the original retrieval results unchanged.
 */
public class TracingContentRetriever implements ContentRetriever {

    private final ContentRetriever delegate;
    private final TraceLogger trace;

    public TracingContentRetriever(
            ContentRetriever delegate,
            TraceLogger trace
    ) {
        this.delegate = delegate;
        this.trace = trace;
    }

    @Override
    public List<Content> retrieve(Query query) {

        List<Content> contents = delegate.retrieve(query);

        List<Map<String, Object>> chunks = new ArrayList<>();

        for (int i = 0; i < contents.size(); i++) {
            Content content = contents.get(i);

            Map<String, Object> chunk = new LinkedHashMap<>();
            chunk.put("index", i + 1);
            chunk.put("score", content.metadata().get(ContentMetadata.SCORE));
            chunk.put(
                    "rerankedScore",
                    content.metadata().get(ContentMetadata.RERANKED_SCORE)
            );
            chunk.put("text", content.textSegment().text());
            chunk.put(
                    "documentMetadata",
                    content.textSegment().metadata().toMap()
            );

            chunks.add(chunk);
        }

        trace.log("rag_retrieval", Map.of(
                "query", query.text(),
                "retrievedCount", contents.size(),
                "chunks", chunks
        ));

        return contents;
    }
}
