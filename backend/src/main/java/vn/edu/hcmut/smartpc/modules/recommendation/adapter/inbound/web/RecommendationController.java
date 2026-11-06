package vn.edu.hcmut.smartpc.modules.recommendation.adapter.inbound.web;

import jakarta.validation.Valid;
import java.net.URI;
import java.util.Objects;
import java.util.UUID;
import org.springframework.http.CacheControl;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import vn.edu.hcmut.smartpc.shared.security.CurrentUser;
import vn.edu.hcmut.smartpc.modules.recommendation.adapter.inbound.web.dto.RecommendationRequests.ConfirmRecommendationRequest;
import vn.edu.hcmut.smartpc.modules.recommendation.adapter.inbound.web.dto.RecommendationRequests.StartRecommendationRequest;
import vn.edu.hcmut.smartpc.modules.recommendation.adapter.inbound.web.dto.RecommendationResponses.DetailResponse;
import vn.edu.hcmut.smartpc.modules.recommendation.adapter.inbound.web.dto.RecommendationResponses.GuidedFallbackResponse;
import vn.edu.hcmut.smartpc.modules.recommendation.adapter.inbound.web.mapper.RecommendationWebMapper;
import vn.edu.hcmut.smartpc.modules.recommendation.application.port.in.ConfirmConstraintsUseCase;
import vn.edu.hcmut.smartpc.modules.recommendation.application.port.in.GetRecommendationUseCase;
import vn.edu.hcmut.smartpc.modules.recommendation.application.port.in.GuidedFallbackUseCase;
import vn.edu.hcmut.smartpc.modules.recommendation.application.port.in.RecommendationViews.RecommendationOutcomeView;
import vn.edu.hcmut.smartpc.modules.recommendation.application.port.in.RecommendationViews.StartRecommendationView;
import vn.edu.hcmut.smartpc.modules.recommendation.application.port.in.RefineRecommendationUseCase;
import vn.edu.hcmut.smartpc.modules.recommendation.application.port.in.StartRecommendationUseCase;
import vn.edu.hcmut.smartpc.modules.recommendation.domain.model.RecommendationStatus;

@RestController
@RequestMapping("/api/v1/recommendation-requests")
public class RecommendationController {

    private final StartRecommendationUseCase start;
    private final ConfirmConstraintsUseCase confirm;
    private final RefineRecommendationUseCase refine;
    private final GuidedFallbackUseCase guidedFallback;
    private final GetRecommendationUseCase get;

    public RecommendationController(StartRecommendationUseCase start, ConfirmConstraintsUseCase confirm,
                                    RefineRecommendationUseCase refine, GuidedFallbackUseCase guidedFallback,
                                    GetRecommendationUseCase get) {
        this.start = Objects.requireNonNull(start, "start");
        this.confirm = Objects.requireNonNull(confirm, "confirm");
        this.refine = Objects.requireNonNull(refine, "refine");
        this.guidedFallback = Objects.requireNonNull(guidedFallback, "guidedFallback");
        this.get = Objects.requireNonNull(get, "get");
    }

    @PostMapping
    public ResponseEntity<?> start(@AuthenticationPrincipal Jwt jwt,
                                   @Valid @RequestBody StartRecommendationRequest request) {
        CurrentUser user = currentUser(jwt);
        String token = user == null ? GuestAccess.newToken() : null;
        StartRecommendationView view = start.start(RecommendationWebMapper.toStartCommand(user, request,
                GuestAccess.hash(token)));
        var response = ResponseEntity.status(view.status() == RecommendationStatus.FALLBACK ? 200 : 201)
                .cacheControl(CacheControl.noStore())
                .location(URI.create("/api/v1/recommendation-requests/" + view.id()));
        if (token != null) {
            response.header(GuestAccess.HEADER, token);
        }
        return response.body(view.status() == RecommendationStatus.FALLBACK
                ? RecommendationWebMapper.toStartFallbackResponse(view)
                : RecommendationWebMapper.toStartResponse(view));
    }

    @PostMapping("/{id}/confirmations")
    public ResponseEntity<?> confirm(@AuthenticationPrincipal Jwt jwt,
                                     @RequestHeader(value = GuestAccess.HEADER, required = false) String guestToken,
                                     @PathVariable("id") UUID id,
                                     @Valid @RequestBody ConfirmRecommendationRequest request) {
        RecommendationOutcomeView view = confirm.confirm(
                RecommendationWebMapper.toConstraintsCommand(currentUser(jwt), id, request,
                        GuestAccess.hash(guestToken)));
        return outcomeResponse(view);
    }

    @PostMapping("/{id}/guided-fallback")
    public GuidedFallbackResponse guidedFallback(@AuthenticationPrincipal Jwt jwt,
                                                 @RequestHeader(value = GuestAccess.HEADER, required = false) String guestToken,
                                                 @PathVariable("id") UUID id) {
        var ref = RecommendationWebMapper.toRef(currentUser(jwt), id, GuestAccess.hash(guestToken));
        return RecommendationWebMapper.toGuidedFallbackResponse(guidedFallback.fallback(ref));
    }

    @GetMapping("/{id}")
    public DetailResponse get(@AuthenticationPrincipal Jwt jwt,
                              @RequestHeader(value = GuestAccess.HEADER, required = false) String guestToken,
                              @PathVariable("id") UUID id) {
        var ref = RecommendationWebMapper.toRef(currentUser(jwt), id, GuestAccess.hash(guestToken));
        return RecommendationWebMapper.toDetailResponse(get.get(ref));
    }

    @PostMapping("/{id}/refinements")
    public ResponseEntity<?> refine(@AuthenticationPrincipal Jwt jwt,
                                    @RequestHeader(value = GuestAccess.HEADER, required = false) String guestToken,
                                     @PathVariable("id") UUID id,
                                    @Valid @RequestBody ConfirmRecommendationRequest request) {
        RecommendationOutcomeView view = refine.refine(
                RecommendationWebMapper.toConstraintsCommand(currentUser(jwt), id, request,
                        GuestAccess.hash(guestToken)));
        return outcomeResponse(view);
    }

    private static ResponseEntity<?> outcomeResponse(RecommendationOutcomeView view) {
        if (view.status() == RecommendationStatus.FALLBACK) {
            return ResponseEntity.ok().cacheControl(CacheControl.noStore())
                    .body(RecommendationWebMapper.toOutcomeFallbackResponse(view));
        }
        return ResponseEntity.ok().cacheControl(CacheControl.noStore())
                .body(RecommendationWebMapper.toOutcomeResponse(view));
    }

    private static CurrentUser currentUser(Jwt jwt) {
        return jwt == null ? null : CurrentUser.from(jwt);
    }
}
