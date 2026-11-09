import { useState } from "react";
import Button from "../../../../components/ui/Button/Button";
import Input from "../../../../components/ui/Input/Input";
import Checkbox from "../../../../components/ui/Checkbox/Checkbox";
import styles from "./AddressForm.module.css";

export const EMPTY_ADDRESS = { label: "", recipientName: "", phone: "", province: "", ward: "", street: "", isDefault: false };

/** Validate theo ràng buộc ShippingAddress của backend (recipientName, phone, street, ward, province bắt buộc). */
export function validateAddress(a) {
  const e = {};
  if (!a.recipientName?.trim()) e.recipientName = "Nhập tên người nhận.";
  if (!/^(0|\+84)\d{9,10}$/.test((a.phone || "").replace(/\s/g, ""))) e.phone = "Số điện thoại không hợp lệ.";
  if (!a.province?.trim()) e.province = "Nhập tỉnh/thành.";
  if (!a.ward?.trim()) e.ward = "Nhập phường/xã, quận/huyện.";
  if (!a.street?.trim()) e.street = "Nhập địa chỉ chi tiết.";
  return e;
}

/** Form địa chỉ dùng chung cho ACC-02 và CHK-01 bước 1. Controlled nếu truyền `value` + `onChange`. */
export default function AddressForm({ value, onChange, initial = EMPTY_ADDRESS, onSubmit, onCancel, submitLabel = "Lưu", showLabel = true, showDefault = true, loading, errors: externalErrors }) {
  const [local, setLocal] = useState(initial);
  const [touched, setTouched] = useState(false);
  const data = value ?? local;
  const set = (k) => (e) => {
    const next = { ...data, [k]: e.target.value };
    onChange ? onChange(next) : setLocal(next);
  };
  const errors = externalErrors ?? (touched ? validateAddress(data) : {});

  const submit = (e) => {
    e.preventDefault();
    setTouched(true);
    if (Object.keys(validateAddress(data)).length) return;
    onSubmit?.(data);
  };

  const Wrapper = onSubmit ? "form" : "div";
  return (
    <Wrapper className={styles.form} onSubmit={onSubmit ? submit : undefined} noValidate>
      {showLabel && <Input label="Tên gợi nhớ" placeholder="VD: Nhà, Công ty" value={data.label || ""} onChange={set("label")} />}
      <div className={styles.row2}>
        <Input label="Người nhận" required placeholder="Nguyễn Văn A" value={data.recipientName} onChange={set("recipientName")} error={errors.recipientName} />
        <Input label="Số điện thoại" required placeholder="0901 234 567" inputMode="tel" value={data.phone} onChange={set("phone")} error={errors.phone} />
      </div>
      <div className={styles.row2}>
        <Input label="Tỉnh/Thành" required placeholder="TP. Hồ Chí Minh" value={data.province} onChange={set("province")} error={errors.province} />
        <Input label="Phường/Xã, Quận/Huyện" required placeholder="Phường 14, Quận 10" value={data.ward} onChange={set("ward")} error={errors.ward} />
      </div>
      <Input label="Địa chỉ chi tiết" required placeholder="268 Lý Thường Kiệt" value={data.street} onChange={set("street")} error={errors.street} />
      {showDefault && (
        <Checkbox
          label="Đặt làm địa chỉ mặc định"
          checked={!!data.isDefault}
          onChange={() => (onChange ? onChange({ ...data, isDefault: !data.isDefault }) : setLocal({ ...data, isDefault: !data.isDefault }))}
        />
      )}
      {onSubmit && (
        <div className={styles.actions}>
          <Button type="submit" loading={loading}>
            {submitLabel}
          </Button>
          {onCancel && (
            <Button variant="ghost" onClick={onCancel}>
              Hủy
            </Button>
          )}
        </div>
      )}
    </Wrapper>
  );
}

export function formatAddress(a) {
  return [a.street, a.ward, a.province].filter(Boolean).join(", ");
}
