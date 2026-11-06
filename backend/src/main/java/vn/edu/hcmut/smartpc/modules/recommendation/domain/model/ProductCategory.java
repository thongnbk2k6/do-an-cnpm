package vn.edu.hcmut.smartpc.modules.recommendation.domain.model;

public enum ProductCategory {
    CPU, MOTHERBOARD, MEMORY, GPU, STORAGE, PSU, CASE, COOLER, ACCESSORY;

    public boolean singleSlot() {
        return this != MEMORY && this != STORAGE;
    }
}
