package my.edu.taylors.ap.rag;

import dev.langchain4j.data.document.Document;
import dev.langchain4j.data.document.loader.FileSystemDocumentLoader;
import dev.langchain4j.data.document.parser.TextDocumentParser;
import dev.langchain4j.data.document.splitter.DocumentSplitters;
import dev.langchain4j.data.segment.TextSegment;
import dev.langchain4j.model.embedding.EmbeddingModel;
import dev.langchain4j.model.embedding.onnx.allminilml6v2.AllMiniLmL6V2EmbeddingModel;
import dev.langchain4j.rag.content.retriever.ContentRetriever;
import dev.langchain4j.rag.content.retriever.EmbeddingStoreContentRetriever;
import dev.langchain4j.store.embedding.EmbeddingStoreIngestor;
import dev.langchain4j.store.embedding.inmemory.InMemoryEmbeddingStore;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;
import java.util.List;
import java.util.stream.Stream;

/**
 * Retrieval-Augmented Generation over the scenario documentation.
 *
 * Documents are split into overlapping chunks, embedded using the
 * all-MiniLM-L6-v2 model, and stored in an embedding store.
 *
 * The store is persisted to runtime/embeddings.json. A SHA-256
 * fingerprint determines whether the documents have changed.
 */
public class KnowledgeBase {

    /**
     * Chunk size and overlap balance useful context with manageable
     * retrieval segments.
     */
    public static final int CHUNK_CHARS = 600;
    public static final int OVERLAP_CHARS = 80;

    /** Maximum number of relevant chunks returned for a query. */
    public static final int MAX_RESULTS = 3;

    /** Minimum similarity score required for a retrieved chunk. */
    public static final double MIN_SCORE = 0.55;

    private final EmbeddingModel embeddingModel;
    private final InMemoryEmbeddingStore<TextSegment> store;
    private final boolean rebuilt;

    private KnowledgeBase(
            EmbeddingModel embeddingModel,
            InMemoryEmbeddingStore<TextSegment> store,
            boolean rebuilt
    ) {
        this.embeddingModel = embeddingModel;
        this.store = store;
        this.rebuilt = rebuilt;
    }

    /**
     * Loads the persisted embedding store when the documents are unchanged.
     * Otherwise, rebuilds and persists the embedding store.
     */
    public static KnowledgeBase openOrBuild(Path docsDir, Path storeFile) {

        EmbeddingModel model = new AllMiniLmL6V2EmbeddingModel();

        String fingerprint = fingerprint(docsDir);

        Path fingerprintFile = storeFile.resolveSibling(
                storeFile.getFileName() + ".sha256"
        );

        try {
            if (Files.exists(storeFile)
                    && Files.exists(fingerprintFile)
                    && Files.readString(
                            fingerprintFile,
                            StandardCharsets.UTF_8
                    ).trim().equals(fingerprint)) {

                return new KnowledgeBase(
                        model,
                        InMemoryEmbeddingStore.fromFile(storeFile),
                        false
                );
            }

            List<Document> documents =
                    FileSystemDocumentLoader.loadDocuments(
                            docsDir,
                            new TextDocumentParser()
                    );

            InMemoryEmbeddingStore<TextSegment> store =
                    new InMemoryEmbeddingStore<>();

            EmbeddingStoreIngestor.builder()
                    .documentSplitter(
                            DocumentSplitters.recursive(
                                    CHUNK_CHARS,
                                    OVERLAP_CHARS
                            )
                    )
                    .embeddingModel(model)
                    .embeddingStore(store)
                    .build()
                    .ingest(documents);

            Path parent = storeFile.toAbsolutePath().getParent();
            Files.createDirectories(parent);

            store.serializeToFile(storeFile);

            Files.writeString(
                    fingerprintFile,
                    fingerprint,
                    StandardCharsets.UTF_8
            );

            return new KnowledgeBase(model, store, true);

        } catch (IOException e) {
            throw new UncheckedIOException(
                    "Knowledge base I/O failed",
                    e
            );
        }
    }

    /**
     * Creates the retriever used by the assistant before responding
     * to a user message.
     */
    public ContentRetriever retriever() {
        return EmbeddingStoreContentRetriever.builder()
                .embeddingStore(store)
                .embeddingModel(embeddingModel)
                .maxResults(MAX_RESULTS)
                .minScore(MIN_SCORE)
                .build();
    }

    public boolean wasRebuilt() {
        return rebuilt;
    }

    /**
     * Calculates a SHA-256 fingerprint using every file under docsDir.
     * Relative file paths and file contents are processed in stable order.
     */
    static String fingerprint(Path docsDir) {

        try (Stream<Path> files = Files.walk(docsDir)) {

            MessageDigest digest = MessageDigest.getInstance("SHA-256");

            for (Path file : files
                    .filter(Files::isRegularFile)
                    .sorted()
                    .toList()) {

                String relativePath = docsDir
                        .relativize(file)
                        .toString();

                digest.update(
                        relativePath.getBytes(StandardCharsets.UTF_8)
                );
                digest.update((byte) 0);

                digest.update(Files.readAllBytes(file));
                digest.update((byte) 0);
            }

            digest.update(
                    ("chunk=" + CHUNK_CHARS + "/" + OVERLAP_CHARS)
                            .getBytes(StandardCharsets.UTF_8)
            );

            return HexFormat.of().formatHex(digest.digest());

        } catch (IOException e) {
            throw new UncheckedIOException(
                    "Cannot read docs folder " + docsDir,
                    e
            );
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }
}
