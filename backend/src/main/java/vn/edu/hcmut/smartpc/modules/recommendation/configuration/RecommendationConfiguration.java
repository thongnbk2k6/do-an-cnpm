package vn.edu.hcmut.smartpc.modules.recommendation.configuration;

import java.time.Clock;
import java.util.UUID;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import vn.edu.hcmut.smartpc.modules.recommendation.application.port.out.AiRecommenderPort;
import vn.edu.hcmut.smartpc.modules.recommendation.application.port.out.BuildEvaluationPort;
import vn.edu.hcmut.smartpc.modules.recommendation.application.port.out.CandidatePoolPort;
import vn.edu.hcmut.smartpc.modules.recommendation.application.port.out.RecommendationRequestRepository;
import vn.edu.hcmut.smartpc.modules.recommendation.application.port.out.UnitOfWork;
import vn.edu.hcmut.smartpc.modules.recommendation.application.service.RecommendationService;

@Configuration
@EnableConfigurationProperties(AiClientProperties.class)
public class RecommendationConfiguration {

    @Bean
    public RecommendationService recommendationService(RecommendationRequestRepository requests,
                                                       AiRecommenderPort ai,
                                                       CandidatePoolPort candidatePool,
                                                       BuildEvaluationPort evaluations,
                                                       UnitOfWork unitOfWork) {
        return new RecommendationService(requests, ai, candidatePool, evaluations, unitOfWork,
                UUID::randomUUID, Clock.systemUTC());
    }
}
