package kz.reviewlens.analysis;

import static org.assertj.core.api.Assertions.assertThat;

import com.sun.net.httpserver.HttpServer;
import java.io.IOException;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.function.UnaryOperator;
import kz.reviewlens.ApiTest;
import kz.reviewlens.config.MlProperties;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.client.RestClient;

class AnalysisWorkerTest extends ApiTest {

    @Autowired
    private AnalysisStore store;

    @Autowired
    private RestClient.Builder restClient;

    private final List<String> requests = new ArrayList<>();
    private HttpServer mlService;
    private UnaryOperator<String> answer;
    private AnalysisWorker worker;

    @BeforeEach
    void startMlService() throws IOException {
        mlService = HttpServer.create(new InetSocketAddress(InetAddress.getLoopbackAddress(), 0), 0);
        mlService.createContext("/predict", exchange -> {
            String request = new String(exchange.getRequestBody().readAllBytes(), StandardCharsets.UTF_8);
            requests.add(request);
            String body = answer.apply(request);
            byte[] bytes = body == null ? new byte[0] : body.getBytes(StandardCharsets.UTF_8);
            exchange.getResponseHeaders().add("Content-Type", "application/json");
            exchange.sendResponseHeaders(body == null ? 500 : 200, bytes.length == 0 ? -1 : bytes.length);
            exchange.getResponseBody().write(bytes);
            exchange.close();
        });
        mlService.start();
        URI url = URI.create("http://127.0.0.1:" + mlService.getAddress().getPort());
        worker = new AnalysisWorker(store,
                new MlClient(restClient, new MlProperties(url, "", Duration.ofSeconds(5))));
    }

    @AfterEach
    void stopMlService() {
        mlService.stop(0);
    }

    @Test
    void savesAspectsFromMlService() {
        long id = addReview(firstBranch, "r-1", 4);
        answer = request -> response(result(id, """
                {"code": "food", "polarity": "positive", "confidence": 0.91},
                {"code": "speed", "polarity": "negative", "confidence": 0.86}
                """));

        worker.processPending();

        assertThat(requests).singleElement().asString()
                .contains("\"language_hint\":\"ru\"")
                .contains("\"requested_model_version\":null");
        assertThat(getStatus(id)).isEqualTo("analyzed");
        assertThat(jdbc.queryForList("""
                select a.model_version || ' ' || r.aspect_code || ' ' || r.polarity
                from aspect_results r join analyses a on a.id = r.analysis_id order by r.aspect_code
                """, String.class)).containsExactly("tfidf-1 food positive", "tfidf-1 speed negative");
    }

    @Test
    void reviewWithoutAspectsIsAnalyzedToo() {
        long id = addReview(firstBranch, "r-1", 4);
        answer = request -> response(result(id, ""));

        worker.processPending();

        assertThat(getStatus(id)).isEqualTo("analyzed");
    }

    @Test
    void detectedLanguageReplacesOnlyUncertain() {
        long uncertain = addReview(firstBranch, "r-1", 4);
        long russian = addReview(firstBranch, "r-2", 4);
        jdbc.update("update reviews set language = 'uncertain' where id = ?", uncertain);
        answer = request -> response(result(uncertain, "") + "," + result(russian, ""));

        worker.processPending();

        assertThat(getLanguage(uncertain)).isEqualTo("mixed_ru_kk");
        assertThat(getLanguage(russian)).isEqualTo("ru");
    }

    @Test
    void badReviewDoesNotSpoilOthers() {
        long good = addReview(firstBranch, "good", 4);
        long bad = addReview(firstBranch, "bad", 4);
        answer = request -> request.contains("Отзыв bad") ? null : response(result(good, ""));

        worker.processPending();

        assertThat(getStatus(good)).isEqualTo("analyzed");
        assertThat(getStatus(bad)).isEqualTo("failed");
        // both together, then the good one, then two more attempts for the bad one
        assertThat(requests).hasSize(4);
    }

    @Test
    void wrongResultIsNotSaved() {
        long unknownAspect = addReview(firstBranch, "r-1", 4);
        answer = request -> response(result(unknownAspect, "{\"code\": \"music\", \"polarity\": \"positive\"}"));
        worker.processPending();

        long repeatedAspect = addReview(firstBranch, "r-2", 4);
        String food = "{\"code\": \"food\", \"polarity\": \"positive\"}";
        answer = request -> response(result(repeatedAspect, food + "," + food));
        worker.processPending();

        long missing = addReview(firstBranch, "r-3", 4);
        answer = request -> response("");
        worker.processPending();

        assertThat(List.of(getStatus(unknownAspect), getStatus(repeatedAspect), getStatus(missing)))
                .containsOnly("failed");
        assertThat(jdbc.queryForObject("select count(*) from analyses", Integer.class)).isZero();
    }

    @Test
    void reviewsWaitWhileServiceIsDown() {
        long id = addReview(firstBranch, "r-1", 4);
        mlService.stop(0);

        for (int i = 0; i < 5; i++) {
            worker.processPending();
        }

        assertThat(getStatus(id)).isEqualTo("pending");
        assertThat(jdbc.queryForObject("select analysis_attempts from reviews", Integer.class)).isZero();
    }

    private String response(String results) {
        return "{\"model_version\": \"tfidf-1\", \"results\": [" + results + "]}";
    }

    private String result(long id, String aspects) {
        return "{\"id\": \"%d\", \"language\": \"mixed_ru_kk\", \"aspects\": [%s]}".formatted(id, aspects);
    }

    private String getStatus(long id) {
        return jdbc.queryForObject("select processing_status from reviews where id = ?", String.class, id);
    }

    private String getLanguage(long id) {
        return jdbc.queryForObject("select language from reviews where id = ?", String.class, id);
    }
}
