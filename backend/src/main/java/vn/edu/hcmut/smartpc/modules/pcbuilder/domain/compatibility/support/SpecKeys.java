package vn.edu.hcmut.smartpc.modules.pcbuilder.domain.compatibility.support;

public final class SpecKeys {
    
    // Bộ xử lý
    public static final String SOCKET = "socket";
    public static final String TDP_W = "tdp_w";
    public static final String CPU_MAX_SUSTAINED_POWER_W = "cpu_max_sustained_power_w";
    public static final String INTEGRATED_GPU = "integrated_gpu";

    // Bo mạch chủ (form_factor cũng được dùng bởi PSU và STORAGE)
    public static final String MEMORY_TYPE = "memory_type";
    public static final String FORM_FACTOR = "form_factor";
    public static final String MEMORY_SLOTS = "memory_slots";
    public static final String MAX_MEMORY_GB = "max_memory_gb";
    public static final String NVME_M2_SLOTS = "nvme_m2_slots";
    public static final String SATA_PORTS = "sata_ports";

    // Bộ nhớ
    public static final String MODULES = "modules";
    public static final String CAPACITY_GB = "capacity_gb";

    // Card đồ họa
    public static final String LENGTH_MM = "length_mm";
    public static final String GPU_BOARD_POWER_W = "gpu_board_power_w";

    // Vỏ máy
    public static final String MAX_MOTHERBOARD_FORM_FACTOR = "max_motherboard_form_factor";
    public static final String MAX_GPU_LENGTH_MM = "max_gpu_length_mm";
    public static final String MAX_COOLER_HEIGHT_MM = "max_cooler_height_mm";
    public static final String CASE_PSU_FORM_FACTOR = "psu_form_factor";

    // Nguồn
    public static final String WATTAGE_W = "wattage_w";

    // Tản nhiệt
    public static final String SUPPORTED_SOCKETS = "supported_sockets";
    public static final String HEIGHT_MM = "height_mm";
    public static final String MAX_TDP_W = "max_tdp_w";

    // Thiết bị lưu trữ
    public static final String INTERFACE = "interface";
    public static final String PROTOCOL = "protocol";

    private SpecKeys() {}
}
