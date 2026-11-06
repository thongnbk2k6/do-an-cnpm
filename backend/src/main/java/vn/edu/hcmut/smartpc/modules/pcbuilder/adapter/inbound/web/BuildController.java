package vn.edu.hcmut.smartpc.modules.pcbuilder.adapter.inbound.web;

import jakarta.validation.Valid;
import java.net.URI;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import vn.edu.hcmut.smartpc.modules.pcbuilder.adapter.inbound.web.dto.BuildAlternativesRequest;
import vn.edu.hcmut.smartpc.modules.pcbuilder.adapter.inbound.web.dto.BuildAlternativesResponse;
import vn.edu.hcmut.smartpc.modules.pcbuilder.adapter.inbound.web.dto.BuildEvaluationResponse;
import vn.edu.hcmut.smartpc.modules.pcbuilder.adapter.inbound.web.dto.BuildManagementRequests.AddItemRequest;
import vn.edu.hcmut.smartpc.modules.pcbuilder.adapter.inbound.web.dto.BuildManagementRequests.CreateBuildRequest;
import vn.edu.hcmut.smartpc.modules.pcbuilder.adapter.inbound.web.dto.BuildManagementRequests.UpdateBuildRequest;
import vn.edu.hcmut.smartpc.modules.pcbuilder.adapter.inbound.web.dto.BuildManagementRequests.UpdateItemRequest;
import vn.edu.hcmut.smartpc.modules.pcbuilder.adapter.inbound.web.dto.BuildManagementResponses.AddItemResponse;
import vn.edu.hcmut.smartpc.modules.pcbuilder.adapter.inbound.web.dto.BuildManagementResponses.BuildDetailResponse;
import vn.edu.hcmut.smartpc.modules.pcbuilder.adapter.inbound.web.dto.BuildManagementResponses.BuildResponse;
import vn.edu.hcmut.smartpc.modules.pcbuilder.adapter.inbound.web.dto.BuildManagementResponses.PageResponse;
import vn.edu.hcmut.smartpc.modules.pcbuilder.adapter.inbound.web.dto.EvaluateBuildRequest;
import vn.edu.hcmut.smartpc.modules.pcbuilder.application.builder.port.in.BuildEvaluationUseCase;
import vn.edu.hcmut.smartpc.modules.pcbuilder.application.builder.port.in.ManageBuildUseCase;
import vn.edu.hcmut.smartpc.modules.pcbuilder.application.builder.port.in.SuggestAlternativesUseCase;
import vn.edu.hcmut.smartpc.modules.pcbuilder.application.common.model.PageSpec;
import vn.edu.hcmut.smartpc.modules.pcbuilder.domain.error.BuildErrorCode;
import vn.edu.hcmut.smartpc.modules.pcbuilder.domain.error.DomainException;
import vn.edu.hcmut.smartpc.modules.pcbuilder.domain.error.FieldIssue;
import vn.edu.hcmut.smartpc.shared.security.CurrentUser;

@RestController
@RequestMapping("/api/v1/builds")
public class BuildController {
    private static final String IF_MATCH = HttpHeaders.IF_MATCH;

    private final BuildEvaluationUseCase evaluation;
    private final ManageBuildUseCase management;
    private final SuggestAlternativesUseCase suggestions;

    public BuildController(BuildEvaluationUseCase evaluation, ManageBuildUseCase management,
                           SuggestAlternativesUseCase suggestions) {
        this.evaluation = Objects.requireNonNull(evaluation, "evaluation");
        this.management = Objects.requireNonNull(management, "management");
        this.suggestions = Objects.requireNonNull(suggestions, "suggestions");
    }

    /** Guest stateless validation from Phase 3. */
    @PostMapping("/validations")
    public BuildEvaluationResponse validate(@Valid @RequestBody EvaluateBuildRequest request) {
        return BuildWebMapper.toResponse(evaluation.evaluate(BuildWebMapper.toLines(request.lines()),
                request.targetBudgetVnd()));
    }

    /** Guest stateless alternatives from Phase 3; retained when saved-build routes are added. */
    @PostMapping("/alternatives")
    public BuildAlternativesResponse alternatives(@Valid @RequestBody BuildAlternativesRequest request) {
        int limit = request.limit() == null ? SuggestAlternativesUseCase.DEFAULT_LIMIT : request.limit();
        return BuildWebMapper.toAlternatives(suggestions.forCandidateBuild(BuildWebMapper.toLines(request.lines()),
                request.productId(), request.targetBudgetVnd(), limit));
    }

    @PostMapping
    @PreAuthorize("hasRole('CUSTOMER')")
    public ResponseEntity<BuildResponse> create(@AuthenticationPrincipal Jwt jwt,
                                                @Valid @RequestBody CreateBuildRequest request) {
        BuildResponse body = BuildManagementWebMapper.toResponse(
                management.create(customerId(jwt), BuildManagementWebMapper.toCreate(request)));
        return ResponseEntity.created(URI.create("/api/v1/builds/" + body.id()))
                .header(HttpHeaders.ETAG, etag(body.version())).body(body);
    }

    @GetMapping
    @PreAuthorize("hasRole('CUSTOMER')")
    public PageResponse<BuildResponse> list(@AuthenticationPrincipal Jwt jwt,
                                            @RequestParam(name = "page", defaultValue = "0") int page,
                                            @RequestParam(name = "size", defaultValue = "20") int size) {
        return BuildManagementWebMapper.toPage(management.list(customerId(jwt), new PageSpec(page, size)));
    }

    @GetMapping("/{buildId}")
    @PreAuthorize("hasRole('CUSTOMER')")
    public ResponseEntity<BuildDetailResponse> get(@AuthenticationPrincipal Jwt jwt,
                                                   @PathVariable("buildId") UUID buildId) {
        BuildDetailResponse body = BuildManagementWebMapper.toDetail(management.get(customerId(jwt), buildId));
        return ResponseEntity.ok().header(HttpHeaders.ETAG, etag(body.build().version())).body(body);
    }

    @PatchMapping("/{buildId}")
    @PreAuthorize("hasRole('CUSTOMER')")
    public ResponseEntity<BuildResponse> update(@AuthenticationPrincipal Jwt jwt,
                                                @PathVariable("buildId") UUID buildId,
                                                @RequestHeader(name = IF_MATCH, required = false) String ifMatch,
                                                @Valid @RequestBody UpdateBuildRequest request) {
        BuildResponse body = BuildManagementWebMapper.toResponse(management.update(customerId(jwt), buildId,
                parseVersion(ifMatch), BuildManagementWebMapper.toUpdate(request)));
        return ResponseEntity.ok().header(HttpHeaders.ETAG, etag(body.version())).body(body);
    }

    @DeleteMapping("/{buildId}")
    @PreAuthorize("hasRole('CUSTOMER')")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@AuthenticationPrincipal Jwt jwt,
                       @PathVariable("buildId") UUID buildId,
                       @RequestHeader(name = IF_MATCH, required = false) String ifMatch) {
        management.delete(customerId(jwt), buildId, parseVersion(ifMatch));
    }

    @PostMapping("/{buildId}/copies")
    @PreAuthorize("hasRole('CUSTOMER')")
    public ResponseEntity<BuildResponse> copy(@AuthenticationPrincipal Jwt jwt,
                                              @PathVariable("buildId") UUID buildId) {
        BuildResponse body = BuildManagementWebMapper.toResponse(management.copy(customerId(jwt), buildId));
        return ResponseEntity.created(URI.create("/api/v1/builds/" + body.id()))
                .header(HttpHeaders.ETAG, etag(body.version())).body(body);
    }

    @PostMapping("/{buildId}/items")
    @PreAuthorize("hasRole('CUSTOMER')")
    public ResponseEntity<AddItemResponse> addItem(@AuthenticationPrincipal Jwt jwt,
                                                   @PathVariable("buildId") UUID buildId,
                                                   @RequestHeader(name = IF_MATCH, required = false) String ifMatch,
                                                   @Valid @RequestBody AddItemRequest request) {
        AddItemResponse body = BuildManagementWebMapper.toAddItem(management.addItem(customerId(jwt), buildId,
                parseVersion(ifMatch), BuildManagementWebMapper.toAddItem(request)));
        return ResponseEntity.ok().header(HttpHeaders.ETAG, etag(body.build().version())).body(body);
    }

    @PatchMapping("/{buildId}/items/{itemId}")
    @PreAuthorize("hasRole('CUSTOMER')")
    public ResponseEntity<BuildResponse> updateItem(@AuthenticationPrincipal Jwt jwt,
                                                    @PathVariable("buildId") UUID buildId,
                                                    @PathVariable("itemId") UUID itemId,
                                                    @RequestHeader(name = IF_MATCH, required = false) String ifMatch,
                                                    @Valid @RequestBody UpdateItemRequest request) {
        BuildResponse body = BuildManagementWebMapper.toResponse(management.updateItem(customerId(jwt), buildId,
                itemId, parseVersion(ifMatch), BuildManagementWebMapper.toUpdateItem(request)));
        return ResponseEntity.ok().header(HttpHeaders.ETAG, etag(body.version())).body(body);
    }

    @DeleteMapping("/{buildId}/items/{itemId}")
    @PreAuthorize("hasRole('CUSTOMER')")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void removeItem(@AuthenticationPrincipal Jwt jwt,
                           @PathVariable("buildId") UUID buildId,
                           @PathVariable("itemId") UUID itemId,
                           @RequestHeader(name = IF_MATCH, required = false) String ifMatch) {
        management.removeItem(customerId(jwt), buildId, itemId, parseVersion(ifMatch));
    }

    @PostMapping("/{buildId}/validations")
    @PreAuthorize("hasRole('CUSTOMER')")
    public BuildEvaluationResponse validateSaved(@AuthenticationPrincipal Jwt jwt,
                                                 @PathVariable("buildId") UUID buildId) {
        return BuildWebMapper.toResponse(management.validate(customerId(jwt), buildId));
    }

    /**
     * API-27: Gợi ý linh kiện thay thế cho cấu hình đã lưu (CUSTOMER).
     * Tham số itemId trên URL chính là productId của dòng cần thay.
     */
    @GetMapping("/{buildId}/items/{itemId}/alternatives")
    @PreAuthorize("hasRole('CUSTOMER')")
    public BuildAlternativesResponse suggestForSavedItem(@AuthenticationPrincipal Jwt jwt,
                                                         @PathVariable("buildId") UUID buildId,
                                                         @PathVariable("itemId") UUID itemId,
                                                         @RequestParam(name = "limit", defaultValue = "5") int limit) {
        return BuildWebMapper.toAlternatives(suggestions.forSavedBuild(customerId(jwt), buildId, itemId, limit));
    }

    private static UUID customerId(Jwt jwt) {
        return CurrentUser.from(Objects.requireNonNull(jwt, "authenticated JWT")).id();
    }

    private static String etag(long version) {
        return "\"" + version + "\"";
    }

    /** Parses this API's numeric entity tag. Missing If-Match leaves database optimistic locking enabled. */
    static Long parseVersion(String ifMatch) {
        if (ifMatch == null || ifMatch.isBlank()) {
            return null;
        }
        String value = ifMatch.trim();
        if (value.length() >= 2 && value.startsWith("\"") && value.endsWith("\"")) {
            value = value.substring(1, value.length() - 1);
        }
        try {
            long version = Long.parseLong(value);
            if (version < 0) {
                throw new NumberFormatException("negative version");
            }
            return version;
        } catch (NumberFormatException exception) {
            throw new DomainException(BuildErrorCode.BUILD_INVALID_VERSION,
                    "Header If-Match phải chứa phiên bản cấu hình là số nguyên không âm.", Map.of(),
                    List.of(new FieldIssue(IF_MATCH, "Phiên bản phải là số nguyên không âm, có thể đặt trong dấu ngoặc kép.")));
        }
    }
}
