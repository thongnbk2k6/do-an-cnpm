package vn.edu.hcmut.smartpc.modules.pcbuilder.domain.compatibility.model;

public record PowerSummary(
    Long sustainedLoadW,
    Long requiredPsuW,
    Long psuW
) {
    
}
