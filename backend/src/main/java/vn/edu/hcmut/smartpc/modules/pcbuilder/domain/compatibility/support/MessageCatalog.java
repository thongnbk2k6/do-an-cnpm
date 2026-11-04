package vn.edu.hcmut.smartpc.modules.pcbuilder.domain.compatibility.support;

public final class MessageCatalog {

    private MessageCatalog() {
    }

    /** Cảnh báo hiển thị khi rule không chạy được do thiếu hoặc không đọc được thông số. */
    public static String missingDataMessage(String productName, String specKey) {
        return "The specification data " + specKey + " for " + productName
                + " is missing or unreadable, so compatibility cannot be confirmed yet.";
    }

    public static String missingDataAction(String specKey) {
        return "Add the " + specKey + " specification data for the product in the catalog.";
    }

    /** Hiển thị khi rule phát sinh ngoại lệ; kết quả được xem là chưa xác minh. */
    public static String ruleFailureMessage(String ruleCode) {
        return "Rule " + ruleCode + " encountered an error while checking; this result has not been verified.";
    }

    public static String ruleFailureAction() {
        return "Review the rule configuration and product data; contact the administrator if the error continues.";
    }
}
