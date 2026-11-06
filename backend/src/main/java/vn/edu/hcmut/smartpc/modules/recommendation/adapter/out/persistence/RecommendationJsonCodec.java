package vn.edu.hcmut.smartpc.modules.recommendation.adapter.out.persistence;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.stereotype.Component;
import vn.edu.hcmut.smartpc.modules.recommendation.domain.model.Constraints;
import vn.edu.hcmut.smartpc.modules.recommendation.domain.model.RecommendationResult;

@Component
public class RecommendationJsonCodec {
    private final ObjectMapper mapper;

    public RecommendationJsonCodec(ObjectMapper mapper) {
        this.mapper = mapper;
    }

    public String writeConstraints(Constraints value) { return write(value); }
    public String writeResult(RecommendationResult value) { return write(value); }
    public Constraints readConstraints(String json) { return read(json, Constraints.class); }
    public RecommendationResult readResult(String json) { return read(json, RecommendationResult.class); }

    private String write(Object value) {
        try {
            return mapper.writeValueAsString(value);
        } catch (JsonProcessingException ex) {
            throw new IllegalStateException("Cannot encode recommendation data", ex);
        }
    }

    private <T> T read(String json, Class<T> type) {
        try {
            return mapper.readValue(json, type);
        } catch (JsonProcessingException ex) {
            throw new IllegalStateException("Cannot decode persisted recommendation data", ex);
        }
    }
}
