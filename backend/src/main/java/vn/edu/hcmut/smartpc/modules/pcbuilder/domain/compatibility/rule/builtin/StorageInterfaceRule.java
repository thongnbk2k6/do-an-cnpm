package vn.edu.hcmut.smartpc.modules.pcbuilder.domain.compatibility.rule.builtin;

import vn.edu.hcmut.smartpc.modules.pcbuilder.domain.compatibility.model.BuildSnapshot;
import vn.edu.hcmut.smartpc.modules.pcbuilder.domain.compatibility.model.ComponentView;
import vn.edu.hcmut.smartpc.modules.pcbuilder.domain.compatibility.model.ProductCategory;
import vn.edu.hcmut.smartpc.modules.pcbuilder.domain.compatibility.model.Severity;
import vn.edu.hcmut.smartpc.modules.pcbuilder.domain.compatibility.rule.CompatibilityRule;
import vn.edu.hcmut.smartpc.modules.pcbuilder.domain.compatibility.rule.RuleParameters;
import vn.edu.hcmut.smartpc.modules.pcbuilder.domain.compatibility.rule.RuleResult;
import vn.edu.hcmut.smartpc.modules.pcbuilder.domain.compatibility.rule.RuleTypeDescriptor;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.OptionalLong;
import java.util.Set;
import java.util.UUID;

import static vn.edu.hcmut.smartpc.modules.pcbuilder.domain.compatibility.support.SpecKeys.FORM_FACTOR;
import static vn.edu.hcmut.smartpc.modules.pcbuilder.domain.compatibility.support.SpecKeys.INTERFACE;
import static vn.edu.hcmut.smartpc.modules.pcbuilder.domain.compatibility.support.SpecKeys.NVME_M2_SLOTS;
import static vn.edu.hcmut.smartpc.modules.pcbuilder.domain.compatibility.support.SpecKeys.PROTOCOL;
import static vn.edu.hcmut.smartpc.modules.pcbuilder.domain.compatibility.support.SpecKeys.SATA_PORTS;

public final class StorageInterfaceRule implements CompatibilityRule {

    private static final String FORM_M2 = "M2";
    private static final String FORM_2_5 = "2_5";
    private static final String FORM_3_5 = "3_5";
    private static final String IFACE_PCIE = "PCIE";
    private static final String IFACE_SATA = "SATA";
    private static final String PROTOCOL_NVME = "NVME";

    private static final RuleTypeDescriptor DESCRIPTOR = new RuleTypeDescriptor(
            RuleCodes.STORAGE_INTERFACE,
            "Storage interfaces and motherboard capacity",
            "M.2 PCIe/NVMe and 2.5/3.5-inch SATA drives must fit the motherboard's M.2 slot and SATA port counts.",
            Severity.BLOCKING,
            false,
            Set.of("detail"),
            List.of(),
            "{detail}",
            "Choose a supported drive configuration or a motherboard with enough M.2 slots and SATA ports.");

    @Override
    public RuleTypeDescriptor descriptor() {
        return DESCRIPTOR;
    }

    @Override
    public Set<String> usedSpecKeys() {
        return Set.of(FORM_FACTOR, INTERFACE, PROTOCOL, NVME_M2_SLOTS, SATA_PORTS);
    }

    @Override
    public Map<ProductCategory, Set<String>> usedSpecKeysByCategory() {
        return Map.of(ProductCategory.STORAGE, Set.of(FORM_FACTOR, INTERFACE, PROTOCOL),
                ProductCategory.MOTHERBOARD, Set.of(NVME_M2_SLOTS, SATA_PORTS));
    }

    @Override
    public List<RuleResult> evaluate(BuildSnapshot snapshot, RuleParameters parameters) {
        List<ComponentView> storages = snapshot.all(ProductCategory.STORAGE);
        if (storages.isEmpty()) {
            return List.of();
        }

        List<RuleResult> results = new ArrayList<>();
        List<UUID> m2Ids = new ArrayList<>();
        List<UUID> sataIds = new ArrayList<>();
        long m2Count = 0L;
        long sataCount = 0L;
        boolean specificationsComplete = true;

        for (ComponentView storage : storages) {
            Optional<String> form = storage.specs().text(FORM_FACTOR);
            Optional<String> iface = storage.specs().text(INTERFACE);
            if (form.isEmpty()) {
                results.add(RuleResult.missingData(storage.productId(), storage.name(), FORM_FACTOR));
                specificationsComplete = false;
                continue;
            }
            if (iface.isEmpty()) {
                results.add(RuleResult.missingData(storage.productId(), storage.name(), INTERFACE));
                specificationsComplete = false;
                continue;
            }

            String storageForm = form.get();
            String storageInterface = iface.get();
            if (FORM_M2.equals(storageForm) && IFACE_PCIE.equals(storageInterface)) {
                Optional<String> protocol = storage.specs().text(PROTOCOL);
                if (protocol.isEmpty()) {
                    results.add(RuleResult.missingData(storage.productId(), storage.name(), PROTOCOL));
                    specificationsComplete = false;
                    continue;
                }
                if (!PROTOCOL_NVME.equals(protocol.get())) {
                    results.add(unsupported(storage, storageForm, storageInterface, protocol.get()));
                    continue;
                }
                m2Count += storage.quantity();
                m2Ids.add(storage.productId());
            } else if ((FORM_2_5.equals(storageForm) || FORM_3_5.equals(storageForm))
                    && IFACE_SATA.equals(storageInterface)) {
                sataCount += storage.quantity();
                sataIds.add(storage.productId());
            } else {
                results.add(unsupported(storage, storageForm, storageInterface, null));
            }
        }

        if (!specificationsComplete) {
            return results;
        }
        Optional<ComponentView> board = snapshot.one(ProductCategory.MOTHERBOARD);
        if (board.isEmpty()) {
            return results;
        }
        ComponentView motherboard = board.get();

        if (m2Count > 0) {
            OptionalLong slots = motherboard.specs().number(NVME_M2_SLOTS);
            if (slots.isEmpty()) {
                results.add(RuleResult.missingData(motherboard.productId(), motherboard.name(), NVME_M2_SLOTS));
            } else if (m2Count > slots.getAsLong()) {
                results.add(RuleResult.violation(withBoard(m2Ids, motherboard), Map.of("detail",
                        "The number of M.2 PCIe/NVMe drives (" + m2Count
                                + ") exceeds the motherboard's M.2 slot count (" + slots.getAsLong() + ").")));
            }
        }
        if (sataCount > 0) {
            OptionalLong ports = motherboard.specs().number(SATA_PORTS);
            if (ports.isEmpty()) {
                results.add(RuleResult.missingData(motherboard.productId(), motherboard.name(), SATA_PORTS));
            } else if (sataCount > ports.getAsLong()) {
                results.add(RuleResult.violation(withBoard(sataIds, motherboard), Map.of("detail",
                        "The number of SATA drives (" + sataCount
                                + ") exceeds the motherboard's SATA port count (" + ports.getAsLong() + ").")));
            }
        }
        return results;
    }

    private static RuleResult unsupported(ComponentView storage, String form, String iface, String protocol) {
        String combination = protocol == null ? form + "/" + iface : form + "/" + iface + "/" + protocol;
        return RuleResult.violation(List.of(storage.productId()), Map.of("detail",
                "Storage combination " + combination + " is not supported in the current release."));
    }

    private static List<UUID> withBoard(List<UUID> ids, ComponentView board) {
        List<UUID> involved = new ArrayList<>(ids.size() + 1);
        involved.addAll(ids);
        involved.add(board.productId());
        return involved;
    }
}
