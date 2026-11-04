package vn.edu.hcmut.smartpc.modules.pcbuilder.domain.compatibility.support;

import java.util.Locale;
import java.util.Objects;
import java.util.Optional;

public enum FormFactor {
    ITX(0),
    MATX(1),
    ATX(2),
    EATX(3);

    private final int sizeOrder;

    FormFactor(int sizeOrder) {
        this.sizeOrder = sizeOrder;
    }

    public static Optional<FormFactor> parse(String raw) {
        if (raw == null) return Optional.empty();
        try {
            return Optional.of(valueOf(raw.strip().toUpperCase(Locale.ROOT)));
        } catch (IllegalArgumentException ex) {
            return Optional.empty();
        }
    }

    public boolean fitsIn(FormFactor maximum) {
        Objects.requireNonNull(maximum, "maximum");
        return sizeOrder <= maximum.sizeOrder;
    }
}
