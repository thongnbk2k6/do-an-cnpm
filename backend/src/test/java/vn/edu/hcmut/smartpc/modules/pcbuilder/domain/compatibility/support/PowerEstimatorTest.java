package vn.edu.hcmut.smartpc.modules.pcbuilder.domain.compatibility.support;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertEquals;

class PowerEstimatorTest {

    @Test
    void referenceBuildGivesSustainedLoadAndRequiredPsu() {
        PowerEstimator.Estimate e = PowerEstimator.estimate(50, 170L, 320L, 30);

        assertEquals(Long.valueOf(540L), e.sustainedLoadW());
        assertEquals(Long.valueOf(702L), e.requiredPsuW());
    }

    @Test
    void roundsRequiredPsuUpToWholeWatt() {
        PowerEstimator.Estimate e = PowerEstimator.estimate(50, 191L, 250L, 30);

        assertEquals(Long.valueOf(491L), e.sustainedLoadW());
        assertEquals(Long.valueOf(639L), e.requiredPsuW()); // 491 nhân 1,3 bằng 638,3, làm tròn lên 639.
    }

    @Test
    void anyFractionRoundsUp() {
        assertEquals(Long.valueOf(2L), PowerEstimator.estimate(0, 1L, 0L, 30).requiredPsuW()); // 1 nhân 1,3, làm tròn
                                                                                               // lên 2.
    }

    @Test
    void zeroMarginReturnsSustainedLoad() {
        assertEquals(Long.valueOf(220L), PowerEstimator.estimate(50, 170L, 0L, 0).requiredPsuW());
    }

    @Test
    void hundredPercentMarginDoublesLoad() {
        assertEquals(Long.valueOf(440L), PowerEstimator.estimate(50, 170L, 0L, 100).requiredPsuW());
    }

    @Test
    void missingCpuPowerGivesNullEstimate() {
        PowerEstimator.Estimate e = PowerEstimator.estimate(50, null, 320L, 30);

        assertNull(e.sustainedLoadW());
        assertNull(e.requiredPsuW());
    }

    @Test
    void missingGpuPowerGivesNullEstimate() {
        PowerEstimator.Estimate e = PowerEstimator.estimate(50, 170L, null, 30);

        assertNull(e.sustainedLoadW());
        assertNull(e.requiredPsuW());
    }

    @Test
    void negativeBaseLoadIsRejected() {
        assertThrows(IllegalArgumentException.class, () -> PowerEstimator.estimate(-1, 170L, 0L, 30));
    }

    @ParameterizedTest
    @ValueSource(ints = { -1, 101 })
    void marginOutsideZeroToHundredIsRejected(int margin) {
        assertThrows(IllegalArgumentException.class, () -> PowerEstimator.estimate(50, 170L, 0L, margin));
    }

    @Test
    void negativeComponentPowerIsRejected() {
        assertThrows(IllegalArgumentException.class, () -> PowerEstimator.estimate(50, -170L, 0L, 30));
    }

    @Test
    void overflowFailsLoudlyInsteadOfWrapping() {
        assertThrows(ArithmeticException.class, () -> PowerEstimator.estimate(0, Long.MAX_VALUE, 1L, 0));
    }
}
