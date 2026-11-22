const SEPAY_CHECKOUT_URL = "https://pay-sandbox.sepay.vn/v1/checkout/init";

export function submitSepayForm({ action, fields }) {
  if (action !== SEPAY_CHECKOUT_URL) {
    throw new Error("Địa chỉ thanh toán SePay không hợp lệ.");
  }

  const form = document.createElement("form");
  form.method = "POST";
  form.action = action;
  form.hidden = true;

  for (const { name, value } of fields) {
    const field = document.createElement("input");
    field.type = "hidden";
    field.name = name;
    field.value = value;
    form.appendChild(field);
  }

  document.body.appendChild(form);
  try {
    HTMLFormElement.prototype.submit.call(form);
  } catch (error) {
    form.remove();
    throw error;
  }
}
