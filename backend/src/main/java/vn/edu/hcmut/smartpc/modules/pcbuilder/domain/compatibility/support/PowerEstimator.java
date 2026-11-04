package vn.edu.hcmut.smartpc.modules.pcbuilder.domain.compatibility.support;

public final class PowerEstimator {
    
    public static final int DEFAULT_BASE_LOAD_W = 50;
    public static final int DEFAULT_SAFETY_MARGIN_PERCENT = 15;

    private static final int MAX_SAFETY_MARGIN_PERCENT = 100;

    public record Estimate(
        Long sustainedLoadW,
        Long requiredPsuW
    ) {
    }

    private PowerEstimator() {}

    public static Estimate estimate(long baseLoadW, Long cpuMaxSustainedW, Long gpuBoardPowerW, int safetyMarginPercent) {
        if (baseLoadW < 0) {
            throw new IllegalArgumentException("baseLoadW must not be negative");
        }
        if (safetyMarginPercent < 0 || safetyMarginPercent > MAX_SAFETY_MARGIN_PERCENT) {
            throw new IllegalArgumentException("safetyMarginPercent must be within 0..100");
        }
        if (cpuMaxSustainedW == null || gpuBoardPowerW == null) {
            return new Estimate(null, null);
        }
        if (cpuMaxSustainedW < 0 || gpuBoardPowerW < 0) {
            throw new IllegalArgumentException("component power must not be negative");
        }
        long sustained = Math.addExact(Math.addExact(baseLoadW, cpuMaxSustainedW), gpuBoardPowerW);
        long scaled = Math.multiplyExact(sustained, 100L + safetyMarginPercent);
        return new Estimate(sustained, (scaled / 100L) + (scaled % 100L == 0L ? 0L : 1L));
    }
}
