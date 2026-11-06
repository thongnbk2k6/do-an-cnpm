package vn.edu.hcmut.smartpc.modules.pcbuilder.domain.builder.service;

import java.util.List;
import vn.edu.hcmut.smartpc.modules.pcbuilder.domain.error.BuildErrorCode;
import vn.edu.hcmut.smartpc.modules.pcbuilder.domain.error.DomainException;

public final class BuildCostCalculator {

    private BuildCostCalculator() {
    }

    public static long lineTotal(long unitPriceVnd, int quantity) {
        try {
            return Math.multiplyExact(unitPriceVnd, quantity);
        } catch (ArithmeticException exception) {
            throw overflow();
        }
    }

    public static long total(List<Long> lineTotals) {
        long total = 0;
        try {
            for (long lineTotal : lineTotals) {
                total = Math.addExact(total, lineTotal);
            }
            return total;
        } catch (ArithmeticException exception) {
            throw overflow();
        }
    }

    // Tính chênh lệch giữa ngân sách dự kiến và tổng tiền.
    public static Long budgetDifference(Long targetBudgetVnd, long totalPriceVnd) {
        return targetBudgetVnd == null ? null : targetBudgetVnd - totalPriceVnd;
    }

    private static DomainException overflow() {
        return new DomainException(BuildErrorCode.BUILD_TOTAL_OVERFLOW,
                "Tổng giá trị cấu hình vượt quá phạm vi giá được hỗ trợ.");
    }
}
