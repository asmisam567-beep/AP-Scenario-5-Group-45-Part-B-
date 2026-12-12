package my.edu.taylors.ap.rag;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class KnowledgeBaseTest {

    @TempDir
    Path tempDir;

    @Test
    void buildsPersistsReloadsAndRebuildsWhenDocumentsChange()
            throws IOException {

        Path docsDir = tempDir.resolve("docs");
        Path runtimeDir = tempDir.resolve("runtime");
        Path storeFile = runtimeDir.resolve("embeddings.json");

        Files.createDirectories(docsDir);

        Path rulesFile = docsDir.resolve("exchange-rules.md");

        Files.writeString(rulesFile, """
                # Exchange Rules

                Buyers and sellers meet at the Library Level 1
                Book Swap Corner between 10 am and 6 pm.
                """);

        KnowledgeBase first = KnowledgeBase.openOrBuild(docsDir, storeFile);

        assertTrue(first.wasRebuilt());
        assertTrue(Files.exists(storeFile));
        assertTrue(Files.exists(
                runtimeDir.resolve("embeddings.json.sha256")
        ));

        KnowledgeBase second = KnowledgeBase.openOrBuild(docsDir, storeFile);

        assertFalse(second.wasRebuilt());

        Files.writeString(rulesFile, """
                # Exchange Rules

                Buyers and sellers meet at the Library Level 1
                Book Swap Corner between 10 am and 6 pm.
                Expressing interest holds a listing for 72 hours.
                """);

        KnowledgeBase third = KnowledgeBase.openOrBuild(docsDir, storeFile);

        assertTrue(third.wasRebuilt());
        assertTrue(Files.exists(storeFile));
    }
}
