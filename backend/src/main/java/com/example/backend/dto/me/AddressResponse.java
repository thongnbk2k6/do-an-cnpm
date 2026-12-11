package com.example.backend.dto.me;

import com.example.backend.entity.CustomerAddress;
import java.util.UUID;

public record AddressResponse(UUID id, String label, String recipientName, String phone,
                              String street, String ward, String province, boolean isDefault) {
    public static AddressResponse from(CustomerAddress a) {
        return new AddressResponse(a.getId(), a.getLabel(), a.getRecipientName(), a.getPhone(),
                a.getStreet(), a.getWard(), a.getProvince(), a.isDefault());
    }
}
