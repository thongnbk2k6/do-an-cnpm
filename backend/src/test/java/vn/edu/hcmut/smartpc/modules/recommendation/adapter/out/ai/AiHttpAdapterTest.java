package vn.edu.hcmut.smartpc.modules.recommendation.adapter.out.ai;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static vn.edu.hcmut.smartpc.modules.recommendation.support.RecommendationTestSupport.*;

import com.sun.net.httpserver.HttpServer;
import java.io.IOException;
import java.net.InetSocketAddress;
import java.time.Duration;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.BiConsumer;
import com.fasterxml.jackson.databind.json.JsonMapper;
import org.junit.jupiter.api.Test;
import vn.edu.hcmut.smartpc.modules.recommendation.configuration.AiClientProperties;
import vn.edu.hcmut.smartpc.modules.recommendation.domain.model.AiUnavailableException;
import vn.edu.hcmut.smartpc.modules.recommendation.domain.model.CandidatePool;
import vn.edu.hcmut.smartpc.modules.recommendation.domain.model.InvalidAiOutputException;

class AiHttpAdapterTest {

    private static AiHttpAdapter adapter(String baseUrl) {
        return new AiHttpAdapter(new AiClientProperties(baseUrl, Duration.ofSeconds(2), Duration.ofSeconds(10), ""));
    }

    @Test
    void serverErrorIsUnavailable() throws IOException {
        HttpServer server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        server.createContext("/", exchange -> {
            exchange.sendResponseHeaders(503, -1);
            exchange.close();
        });
        server.start();
        try {
            String base = "http://127.0.0.1:" + server.getAddress().getPort();
            assertThrows(AiUnavailableException.class, () -> adapter(base).extractConstraints("Gaming PC"));
        } finally {
            server.stop(0);
        }
    }

    @Test
    void refusedConnectionIsUnavailable() throws IOException {
        HttpServer server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        server.start();
        int port = server.getAddress().getPort();
        server.stop(0);
        String base = "http://127.0.0.1:" + port;
        assertThrows(AiUnavailableException.class, () -> adapter(base).extractConstraints("Gaming PC"));
    }

    @Test
    void actualJacksonDecodesConstraintsAndGroundedCandidatesAndSendsStock() throws IOException {
        withResponse("{\"budgetVnd\":30000000,\"useCase\":\"GAMING\",\"preferredBrands\":[\"AMD\"]}", (client, request) -> {
            var constraints = client.extractConstraints("Gaming PC");
            assertEquals(30_000_000L, constraints.budgetVnd());
            assertEquals(List.of("AMD"), constraints.preferredBrands());
        });
        String proposal = JsonMapper.builder().build().writeValueAsString(Map.of("candidates",
                List.of(Map.of("explanation", "Balanced build", "lines", completeLines()))));
        withResponse(proposal, (client, request) -> {
            var decoded = client.recommend(budget(30_000_000L), CandidatePool.of(catalog(), 30_000_000L));
            assertEquals(completeLines(), decoded.candidates().get(0).lines());
            assertTrue(request.get().contains("\"availableQuantity\":5"));
            assertTrue(request.get().contains("\"maxCandidates\":3"));
            assertTrue(request.get().contains("\"brand\""));
        });
    }

    @Test
    void malformedAndFractionalAiOutputAreRejected() throws IOException {
        withResponse("{\"budgetVnd\":20000000.5}", (client, request) ->
                assertThrows(InvalidAiOutputException.class, () -> client.extractConstraints("Gaming PC")));
        String fractional = "{\"candidates\":[{\"lines\":[{\"category\":\"CPU\",\"productId\":\""
                + id(101) + "\",\"quantity\":1.5}]}]}";
        withResponse(fractional, (client, request) -> assertThrows(InvalidAiOutputException.class,
                () -> client.recommend(budget(30_000_000L), CandidatePool.of(catalog(), 30_000_000L))));
        withResponse("invalid JSON", (client, request) ->
                assertThrows(InvalidAiOutputException.class, () -> client.extractConstraints("Gaming PC")));
    }

    @Test
    void requestTimeoutBecomesAnUnavailableAiResult() throws IOException {
        CountDownLatch release = new CountDownLatch(1);
        HttpServer server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        server.createContext("/", exchange -> {
            try {
                release.await(5, TimeUnit.SECONDS);
            } catch (InterruptedException ex) {
                Thread.currentThread().interrupt();
            } finally {
                exchange.close();
            }
        });
        server.start();
        try {
            AiHttpAdapter client = new AiHttpAdapter(new AiClientProperties(
                    "http://127.0.0.1:" + server.getAddress().getPort(), Duration.ofSeconds(1), Duration.ofMillis(150), ""));
            AiUnavailableException ex = assertThrows(AiUnavailableException.class, () -> client.extractConstraints("Gaming PC"));
            assertTrue(ex.getCause() instanceof java.net.http.HttpTimeoutException);
        } finally {
            release.countDown();
            server.stop(0);
        }
    }

    private static void withResponse(String body, BiConsumer<AiHttpAdapter, AtomicReference<String>> check) throws IOException {
        AtomicReference<String> request = new AtomicReference<>();
        HttpServer server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        server.createContext("/", exchange -> {
            request.set(new String(exchange.getRequestBody().readAllBytes(), StandardCharsets.UTF_8));
            byte[] bytes = body.getBytes(StandardCharsets.UTF_8);
            exchange.getResponseHeaders().set("Content-Type", "application/json");
            exchange.sendResponseHeaders(200, bytes.length);
            exchange.getResponseBody().write(bytes);
            exchange.close();
        });
        server.start();
        try {
            check.accept(adapter("http://127.0.0.1:" + server.getAddress().getPort()), request);
        } finally {
            server.stop(0);
        }
    }
}
