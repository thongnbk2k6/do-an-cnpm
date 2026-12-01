import { submitSepayForm } from "./submitSepayForm";

test("submit form POST SePay Sandbox với đúng các field backend đã ký", () => {
  const action = "https://pay-sandbox.sepay.vn/v1/checkout/init";
  const fields = [{ name: "order_amount", value: "100000" }, { name: "signature", value: "signed+value=" }];
  const submit = jest.spyOn(HTMLFormElement.prototype, "submit").mockImplementation(() => {});
  try {
    submitSepayForm({ action, fields });
    const form = submit.mock.instances[0];
    expect(form.action).toBe(action);
    expect(form.method).toBe("post");
    expect(Array.from(form.elements, ({ name, value }) => ({ name, value }))).toEqual(fields);
    form.remove();

    expect(() => submitSepayForm({ action: "https://pay-sandbox.sepay.vn.example.test/v1/checkout/init", fields })).toThrow();
    expect(submit).toHaveBeenCalledTimes(1);
  } finally {
    submit.mockRestore();
  }
});
