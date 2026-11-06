package vn.edu.hcmut.smartpc.modules.recommendation.adapter.out.ai;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.net.http.HttpTimeoutException;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.json.JsonMapper;
import vn.edu.hcmut.smartpc.modules.recommendation.adapter.out.ai.AiWire.CandidateWire;
import vn.edu.hcmut.smartpc.modules.recommendation.adapter.out.ai.AiWire.ConstraintsWire;
import vn.edu.hcmut.smartpc.modules.recommendation.adapter.out.ai.AiWire.ExtractRequest;
import vn.edu.hcmut.smartpc.modules.recommendation.adapter.out.ai.AiWire.LineWire;
import vn.edu.hcmut.smartpc.modules.recommendation.adapter.out.ai.AiWire.PoolItem;
import vn.edu.hcmut.smartpc.modules.recommendation.adapter.out.ai.AiWire.RecommendRequest;
import vn.edu.hcmut.smartpc.modules.recommendation.adapter.out.ai.AiWire.RecommendResponse;
import vn.edu.hcmut.smartpc.modules.recommendation.application.port.out.AiRecommenderPort;
import vn.edu.hcmut.smartpc.modules.recommendation.configuration.AiClientProperties;
import vn.edu.hcmut.smartpc.modules.recommendation.domain.model.AiProposal;
import vn.edu.hcmut.smartpc.modules.recommendation.domain.model.AiUnavailableException;
import vn.edu.hcmut.smartpc.modules.recommendation.domain.model.CandidateLine;
import vn.edu.hcmut.smartpc.modules.recommendation.domain.model.CandidatePool;
import vn.edu.hcmut.smartpc.modules.recommendation.domain.model.Constraints;
import vn.edu.hcmut.smartpc.modules.recommendation.domain.model.InvalidAiOutputException;
import vn.edu.hcmut.smartpc.modules.recommendation.domain.model.UseCase;
import vn.edu.hcmut.smartpc.modules.recommendation.domain.error.DomainException;
import vn.edu.hcmut.smartpc.modules.recommendation.domain.model.ProductCategory;

@Component
public class AiHttpAdapter implements AiRecommenderPort {

    private static final Logger LOG = LoggerFactory.getLogger(AiHttpAdapter.class);

    private final HttpClient client;
    private final JsonMapper mapper = JsonMapper.builder()
            .disable(com.fasterxml.jackson.databind.DeserializationFeature.ACCEPT_FLOAT_AS_INT)
            .disable(com.fasterxml.jackson.databind.MapperFeature.ALLOW_COERCION_OF_SCALARS)
            .enable(com.fasterxml.jackson.databind.DeserializationFeature.FAIL_ON_TRAILING_TOKENS)
            .build();
    private final URI extractUri;
    private final URI recommendUri;
    private final Duration totalTimeout;
    private final String apiKey;

    public AiHttpAdapter(AiClientProperties properties) {
        Objects.requireNonNull(properties, "properties");
        String base = properties.baseUrl() == null ? "" : properties.baseUrl().strip();
        String root = base.endsWith("/") ? base.substring(0, base.length() - 1) : base;
        this.extractUri = base.isEmpty() ? null : URI.create(root + "/v1/constraints:extract");
        this.recommendUri = base.isEmpty() ? null : URI.create(root + "/v1/builds:recommend");
        this.totalTimeout = Objects.requireNonNull(properties.totalTimeout(), "totalTimeout");
        this.apiKey = properties.apiKey() == null ? "" : properties.apiKey().strip();
        this.client = extractUri == null ? null : HttpClient.newBuilder()
                .connectTimeout(Objects.requireNonNull(properties.connectTimeout(), "connectTimeout"))
                .build();
    }

    @Override
    public Constraints extractConstraints(String prompt) {
        String body = write(new ExtractRequest(prompt));
        ConstraintsWire wire = read(post(extractUri, body), ConstraintsWire.class);
        if (wire == null) {
            throw new InvalidAiOutputException("AI returned empty constraints");
        }
        return toConstraints(wire);
    }

    @Override
    public AiProposal recommend(Constraints constraints, CandidatePool pool) {
        List<PoolItem> items = new ArrayList<>();
        for (ProductCategory category : CandidatePool.CATEGORIES) {
            for (var product : pool.products(category)) {
                items.add(new PoolItem(product.productId(), product.category().name(), product.name(),
                        product.unitPriceVnd(), product.specs(), product.brand(), product.availableQuantity()));
            }
        }
        RecommendRequest request = new RecommendRequest(toWire(constraints), items, AiProposal.MAX_CANDIDATES);
        RecommendResponse wire = read(post(recommendUri, write(request)), RecommendResponse.class);
        if (wire == null || wire.candidates() == null) {
            throw new InvalidAiOutputException("AI returned no candidate list");
        }
        AiProposal proposal = toProposal(wire);
        proposal.validateAgainst(pool);
        return proposal;
    }

    private String post(URI uri, String body) {
        if (uri == null) {
            throw new AiUnavailableException("AI service is not configured");
        }
        HttpRequest.Builder builder = HttpRequest.newBuilder(uri)
                .timeout(totalTimeout)
                .header("Content-Type", "application/json")
                .header("Accept", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(body, StandardCharsets.UTF_8));
        if (!apiKey.isEmpty()) {
            builder.header("Authorization", "Bearer " + apiKey);
        }
        try {
            HttpResponse<String> response = client.send(builder.build(),
                    HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
            int status = response.statusCode();
            if (status < 200 || status >= 300) {
                LOG.info("AI returned HTTP {} at {}", status, uri.getPath());
                throw new AiUnavailableException("AI returned HTTP " + status);
            }
            return response.body();
        } catch (HttpTimeoutException ex) {
            throw new AiUnavailableException("AI request timed out", ex);
        } catch (IOException ex) {
            throw new AiUnavailableException("AI network request failed", ex);
        } catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
            throw new AiUnavailableException("AI request was interrupted", ex);
        }
    }

    private String write(Object value) {
        try {
            return mapper.writeValueAsString(value);
        } catch (JsonProcessingException ex) {
            throw new IllegalStateException("Cannot encode the AI request", ex);
        }
    }

    private <T> T read(String body, Class<T> type) {
        try {
            return mapper.readValue(body, type);
        } catch (JsonProcessingException ex) {
            throw new InvalidAiOutputException("AI output does not match the schema", ex);
        }
    }

    private static ConstraintsWire toWire(Constraints constraints) {
        List<String> priorities = constraints.priorities().stream().map(Enum::name).toList();
        return new ConstraintsWire(constraints.budgetVnd(),
                constraints.useCase() == null ? null : constraints.useCase().name(),
                constraints.resolution(), constraints.preferredBrands(), priorities);
    }

    private static Constraints toConstraints(ConstraintsWire wire) {
        try {
            UseCase useCase = wire.useCase() == null || wire.useCase().isBlank()
                    ? null
                    : UseCase.valueOf(wire.useCase().strip().toUpperCase(Locale.ROOT));
            List<ProductCategory> priorities = new ArrayList<>();
            if (wire.priorities() != null) {
                for (String priority : wire.priorities()) {
                    if (priority == null) {
                        throw new InvalidAiOutputException("AI returned a null priority category");
                    }
                    priorities.add(ProductCategory.valueOf(priority.strip().toUpperCase(Locale.ROOT)));
                }
            }
            return new Constraints(wire.budgetVnd(), useCase, wire.resolution(),
                    wire.preferredBrands() == null ? List.of() : wire.preferredBrands(), priorities);
        } catch (DomainException | IllegalArgumentException ex) {
            throw new InvalidAiOutputException("AI returned invalid constraints", ex);
        }
    }

    private static AiProposal toProposal(RecommendResponse wire) {
        List<AiProposal.Candidate> candidates = new ArrayList<>();
        for (CandidateWire candidate : wire.candidates()) {
            if (candidate == null || candidate.lines() == null) {
                throw new InvalidAiOutputException("AI candidate has no component list");
            }
            List<CandidateLine> lines = new ArrayList<>();
            for (LineWire line : candidate.lines()) {
                lines.add(toLine(line));
            }
            candidates.add(new AiProposal.Candidate(candidate.explanation(), lines));
        }
        return new AiProposal(candidates);
    }

    private static CandidateLine toLine(LineWire line) {
        if (line == null || line.category() == null || line.productId() == null || line.quantity() == null) {
            throw new InvalidAiOutputException("AI component is missing required fields");
        }
        try {
            return new CandidateLine(
                    ProductCategory.valueOf(line.category().strip().toUpperCase(Locale.ROOT)),
                    UUID.fromString(line.productId().strip()),
                    line.quantity());
        } catch (IllegalArgumentException ex) {
            throw new InvalidAiOutputException("AI returned an invalid component", ex);
        }
    }
}
