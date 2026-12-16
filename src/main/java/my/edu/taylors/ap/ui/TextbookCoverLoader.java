package my.edu.taylors.ap.ui;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import javafx.application.Platform;
import javafx.geometry.Pos;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import my.edu.taylors.ap.scenario.textbooks.Book;

import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.Locale;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;

public final class TextbookCoverLoader {

    private static final HttpClient CLIENT = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(10))
            .build();

    private static final ConcurrentMap<String, CompletableFuture<String>> CACHE =
            new ConcurrentHashMap<>();

    private TextbookCoverLoader() {
    }

    public static void load(Book book, StackPane container, VBox fallback) {
        ImageView imageView = new ImageView();
        imageView.setFitWidth(220);
        imageView.setFitHeight(145);
        imageView.setPreserveRatio(true);
        imageView.setVisible(false);

        StackPane.setAlignment(imageView, Pos.CENTER);
        container.getChildren().add(imageView);

        findCover(book.title()).thenAccept(coverUrl -> {
            if (coverUrl == null || coverUrl.isBlank()) {
                return;
            }

            Platform.runLater(() -> {
                Image image = new Image(coverUrl, true);

                image.errorProperty().addListener((obs, oldValue, failed) -> {
                    if (failed) {
                        imageView.setVisible(false);
                        fallback.setVisible(true);
                        fallback.setManaged(true);
                    }
                });

                image.progressProperty().addListener((obs, oldValue, progress) -> {
                    if (progress.doubleValue() >= 1.0 && !image.isError()) {
                        imageView.setImage(image);
                        imageView.setVisible(true);
                        fallback.setVisible(false);
                        fallback.setManaged(false);
                    }
                });

                if (image.getProgress() >= 1.0 && !image.isError()) {
                    imageView.setImage(image);
                    imageView.setVisible(true);
                    fallback.setVisible(false);
                    fallback.setManaged(false);
                }
            });
        }).exceptionally(error -> null);
    }

    private static CompletableFuture<String> findCover(String title) {
        String key = title.toLowerCase(Locale.ROOT).trim();

        return CACHE.computeIfAbsent(key, ignored -> {
            String encoded = URLEncoder.encode(title, StandardCharsets.UTF_8);

            String url = "https://openlibrary.org/search.json?title="
                    + encoded
                    + "&limit=15&fields=title,cover_i";

            HttpRequest request = HttpRequest.newBuilder()
                    .uri(URI.create(url))
                    .timeout(Duration.ofSeconds(15))
                    .header("User-Agent", "CampusBooksStudentProject/1.0")
                    .header("Accept", "application/json")
                    .GET()
                    .build();

            return CLIENT.sendAsync(request, HttpResponse.BodyHandlers.ofString())
                    .thenApply(HttpResponse::body)
                    .thenApply(json -> selectCover(json, title))
                    .exceptionally(error -> null);
        });
    }

    private static String selectCover(String json, String requestedTitle) {
        try {
            JsonObject root = JsonParser.parseString(json).getAsJsonObject();

            if (!root.has("docs")) {
                return null;
            }

            JsonArray results = root.getAsJsonArray("docs");
            String target = normalise(requestedTitle);

            int bestScore = -1;
            Integer bestCoverId = null;

            for (int i = 0; i < results.size(); i++) {
                JsonObject result = results.get(i).getAsJsonObject();

                if (!result.has("cover_i") || !result.has("title")) {
                    continue;
                }

                String candidate = normalise(result.get("title").getAsString());
                int score = 0;

                if (candidate.equals(target)) {
                    score = 1000;
                } else if (candidate.contains(target)) {
                    score = 900;
                } else if (target.contains(candidate)) {
                    score = 800;
                } else {
                    for (String word : target.split(" ")) {
                        if (word.length() > 2 && candidate.contains(word)) {
                            score += 10;
                        }
                    }
                }

                if (score > bestScore) {
                    bestScore = score;
                    bestCoverId = result.get("cover_i").getAsInt();
                }
            }

            if (bestCoverId == null || bestScore < 20) {
                return null;
            }

            return "https://covers.openlibrary.org/b/id/"
                    + bestCoverId + "-M.jpg";

        } catch (Exception ignored) {
            return null;
        }
    }

    private static String normalise(String value) {
        return value.toLowerCase(Locale.ROOT)
                .replaceAll("[^a-z0-9 ]", " ")
                .replaceAll("\\s+", " ")
                .trim();
    }
}
