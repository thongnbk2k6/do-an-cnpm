package vn.edu.hcmut.smartpc.modules.pcbuilder.domain.compatibility.support;

import vn.edu.hcmut.smartpc.modules.pcbuilder.domain.compatibility.model.ProductCategory;

public final class MessageCatalog {

    private MessageCatalog() {
    }

    /** Tạo thông báo khi thiếu hoặc không đọc được thông số. */
    public static String missingDataMessage(String productName, String specKey) {
        return "Thông số " + specName(specKey) + " của sản phẩm " + productName
                + " đang thiếu hoặc không đọc được nên chưa thể xác nhận tính tương thích.";
    }

    public static String missingDataAction(String specKey) {
        return "Bổ sung thông số " + specName(specKey) + " cho sản phẩm trong danh mục.";
    }

    /** Hiển thị khi rule phát sinh ngoại lệ; kết quả được xem là chưa xác minh. */
    public static String ruleFailureMessage(String ruleCode) {
        return "Quy tắc " + ruleCode + " gặp lỗi khi kiểm tra; kết quả này chưa được xác minh.";
    }

    public static String ruleFailureAction() {
        return "Kiểm tra cấu hình quy tắc và dữ liệu sản phẩm; liên hệ quản trị viên nếu lỗi vẫn tiếp diễn.";
    }

    public static String categoryName(ProductCategory category) {
        return switch (category) {
            case CPU -> "CPU";
            case MOTHERBOARD -> "bo mạch chủ";
            case MEMORY -> "RAM";
            case GPU -> "card đồ họa";
            case STORAGE -> "ổ lưu trữ";
            case PSU -> "bộ nguồn";
            case CASE -> "vỏ máy";
            case COOLER -> "tản nhiệt CPU";
            case ACCESSORY -> "phụ kiện";
        };
    }

    private static String specName(String key) {
        return switch (key) {
            case SpecKeys.SOCKET -> "socket";
            case SpecKeys.TDP_W -> "TDP (W)";
            case SpecKeys.CPU_MAX_SUSTAINED_POWER_W -> "công suất duy trì tối đa của CPU (W)";
            case SpecKeys.INTEGRATED_GPU -> "đồ họa tích hợp";
            case SpecKeys.MEMORY_TYPE -> "loại RAM";
            case SpecKeys.FORM_FACTOR -> "chuẩn kích cỡ";
            case SpecKeys.MEMORY_SLOTS -> "số khe RAM";
            case SpecKeys.MAX_MEMORY_GB -> "dung lượng RAM tối đa (GB)";
            case SpecKeys.NVME_M2_SLOTS -> "số khe M.2 NVMe";
            case SpecKeys.SATA_PORTS -> "số cổng SATA";
            case SpecKeys.MODULES -> "số thanh RAM trong mỗi bộ";
            case SpecKeys.CAPACITY_GB -> "dung lượng (GB)";
            case SpecKeys.LENGTH_MM -> "chiều dài (mm)";
            case SpecKeys.GPU_BOARD_POWER_W -> "công suất card đồ họa (W)";
            case SpecKeys.MAX_MOTHERBOARD_FORM_FACTOR -> "chuẩn bo mạch chủ lớn nhất được hỗ trợ";
            case SpecKeys.MAX_GPU_LENGTH_MM -> "chiều dài card đồ họa tối đa (mm)";
            case SpecKeys.MAX_COOLER_HEIGHT_MM -> "chiều cao tản nhiệt tối đa (mm)";
            case SpecKeys.CASE_PSU_FORM_FACTOR -> "chuẩn kích cỡ bộ nguồn được hỗ trợ";
            case SpecKeys.WATTAGE_W -> "công suất bộ nguồn (W)";
            case SpecKeys.SUPPORTED_SOCKETS -> "các socket được hỗ trợ";
            case SpecKeys.HEIGHT_MM -> "chiều cao (mm)";
            case SpecKeys.MAX_TDP_W -> "TDP tối đa được hỗ trợ (W)";
            case SpecKeys.INTERFACE -> "giao tiếp kết nối";
            case SpecKeys.PROTOCOL -> "giao thức";
            case "cooler_included" -> "tản nhiệt đi kèm CPU";
            default -> key;
        };
    }
}
