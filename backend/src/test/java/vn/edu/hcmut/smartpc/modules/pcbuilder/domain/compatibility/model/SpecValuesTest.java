package vn.edu.hcmut.smartpc.modules.pcbuilder.domain.compatibility.model;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.OptionalLong;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class SpecValuesTest {

    @Test
    void keysAreMatchedCaseInsensitively() {
        SpecValues specs = SpecValues.of(Map.of("Socket", "am5"));

        assertEquals(Optional.of("AM5"), specs.text("SOCKET"));
        assertEquals(Optional.of("AM5"), specs.text("socket"));
    }

    @Test
    void valuesAreTrimmedAndBlankEntriesAreDropped() {
        SpecValues specs = SpecValues.of(Map.of("socket", "  AM5  ", "tdp_w", "   "));

        assertEquals(Map.of("socket", "AM5"), specs.asMap());
        assertEquals(Optional.empty(), specs.text("tdp_w"));
    }

    @Test
    void nullKeysAndValuesAreSkipped() {
        Map<String, String> raw = new HashMap<>();
        raw.put(null, "x");
        raw.put("socket", null);
        raw.put("tdp_w", "125");

        assertEquals(Map.of("tdp_w", "125"), SpecValues.of(raw).asMap());
    }

    @Test
    void textIsReturnedUpperCased() {
        assertEquals(Optional.of("LGA1700"), SpecValues.of(Map.of("socket", "lga1700")).text("socket"));
    }

    @Test
    void numberParsesIntegerAfterTrimming() {
        assertEquals(OptionalLong.of(850), SpecValues.of(Map.of("wattage_w", " 850 ")).number("wattage_w"));
    }

    @ParameterizedTest
    @ValueSource(strings = { "850W", "12.5", "1,000", "abc", "99999999999999999999" })
    void invalidNumbersReturnEmptyInsteadOfThrowing(String raw) {
        assertEquals(OptionalLong.empty(), SpecValues.of(Map.of("wattage_w", raw)).number("wattage_w"));
    }

    @Test
    void absentNumberReturnsEmpty() {
        assertEquals(OptionalLong.empty(), SpecValues.of(Map.of()).number("wattage_w"));
    }

    @Test
    void numberLookupKeyIsNormalisedToo() {
        assertEquals(OptionalLong.of(650), SpecValues.of(Map.of("wattage_w", "650")).number("WATTAGE_W"));
    }

    @Test
    void booleanAcceptsAnyCaseAndRejectsOtherWords() {
        assertEquals(Optional.of(true), SpecValues.of(Map.of("integrated_gpu", "TRUE")).bool("integrated_gpu"));
        assertEquals(Optional.of(false), SpecValues.of(Map.of("integrated_gpu", "False")).bool("integrated_gpu"));
        assertEquals(Optional.empty(), SpecValues.of(Map.of("integrated_gpu", "yes")).bool("integrated_gpu"));
    }

    @Test
    void listSplitsCommaSeparatedValuesAndDropsEmptyItems() {
        SpecValues specs = SpecValues.of(Map.of("supported_sockets", " lga1700, am5 ,,lga1851 "));

        assertEquals(List.of("LGA1700", "AM5", "LGA1851"), specs.list("supported_sockets"));
    }

    @Test
    void absentOrBlankListIsEmpty() {
        assertEquals(List.of(), SpecValues.of(Map.of()).list("supported_sockets"));
        assertEquals(List.of(), SpecValues.of(Map.of("supported_sockets", " , ")).list("supported_sockets"));
    }

    @Test
    void nullLookupKeyIsRejected() {
        assertThrows(NullPointerException.class, () -> SpecValues.of(Map.of()).text(null));
    }

    @Test
    void asMapIsReadOnly() {
        assertThrows(UnsupportedOperationException.class,
                () -> SpecValues.of(Map.of("socket", "AM5")).asMap().put("x", "y"));
    }
}