import { fromApiConstraints, toApiConstraints } from "./aiMapping";
import { EMPTY_CONSTRAINTS } from "./parsePrompt";

test("toApiConstraints maps owned labels to category codes and drops invalid budget", () => {
  const api = toApiConstraints({ ...EMPTY_CONSTRAINTS, budget: 3_000_000, purpose: "GAMING", owned: ["SSD", "Màn hình", "Nguồn"] });

  expect(api.budget).toBeNull();
  expect(api.purpose).toBe("GAMING");
  expect(api.owned).toEqual(["STORAGE", "PSU"]);
  expect(api).not.toHaveProperty("required");
});

test("fromApiConstraints keeps FE-only fields and maps codes back to labels", () => {
  const base = { ...EMPTY_CONSTRAINTS, owned: ["Màn hình"], required: ["WiFi"] };
  const fe = fromApiConstraints({ budget: 25_000_000, purpose: "GAMING", cpuBrand: "AMD", priorities: ["GPU"], owned: ["STORAGE"] }, base);

  expect(fe.budget).toBe(25_000_000);
  expect(fe.cpuBrand).toBe("AMD");
  expect(fe.gpuBrand).toBeNull();
  expect(fe.owned).toEqual(["SSD", "Màn hình"]);
  expect(fe.required).toEqual(["WiFi"]);
});

test("round trip keeps constraints stable", () => {
  const fe = { ...EMPTY_CONSTRAINTS, budget: 15_000_000, purpose: "OFFICE", owned: ["Case"] };
  expect(fromApiConstraints(toApiConstraints(fe), fe)).toEqual(fe);
});
