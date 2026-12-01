import { useState } from "react";
import Icon from "../../../../components/ui/Icon/Icon";
import Button from "../../../../components/ui/Button/Button";
import Input, { Select, Textarea } from "../../../../components/ui/Input/Input";
import { Drawer } from "../../../../components/ui/Modal/Modal";
import { Alert } from "../../../../components/ui/misc/misc";
import { adminApi } from "../../../../api/adminApi";
import { SPEC_LABELS } from "../../../../utils/format";
import { useAdminMutation } from "../../hooks/useAdmin";
import styles from "../../components/admin.module.css";

/** Spec bắt buộc theo category (dùng cho kiểm tra tương thích) — xem comment trong db/init/006_seed.sql. */
const REQUIRED_SPECS = {
  CPU: ["socket", "tdpW"],
  MAINBOARD: ["socket", "ramType", "formFactor", "m2Slots"],
  RAM: ["ramType", "capacityGB"],
  GPU: ["tdpW", "lengthMm", "recommendedPsuW"],
  PSU: ["wattage"],
  CASE: ["formFactors", "maxGpuLengthMm", "maxCoolerHeightMm"],
  COOLER: ["sockets", "heightMm", "maxTdpW"],
  STORAGE: ["type", "capacityGB"],
};

const parseValue = (v) => {
  if (v === "true" || v === "false") return v === "true";
  if (v !== "" && !Number.isNaN(Number(v))) return Number(v);
  if (v.includes(",")) return v.split(",").map((x) => x.trim());
  return v;
};

/** ADM-03 Thêm / sửa sản phẩm (validation + spec tương thích). */
export default function ProductEditor({ product, categories, onClose }) {
  const isNew = !product;
  const [form, setForm] = useState({
    sku: product?.sku || "",
    name: product?.name || "",
    brand: product?.brand || "",
    category: product?.category || categories[0]?.code || "",
    price: product?.price ?? "",
    quantity: product?.availableQuantity ?? 0,
    stockReason: "",
    imageUrl: product?.imageUrl || "",
    description: product?.description || "",
  });
  const [specs, setSpecs] = useState(() => {
    const s = Object.entries(product?.specifications || {}).map(([k, v]) => ({ k, v: Array.isArray(v) ? v.join(", ") : String(v) }));
    return s.length ? s : (REQUIRED_SPECS[form.category] || []).map((k) => ({ k, v: "" }));
  });
  const [errors, setErrors] = useState({});

  // Sửa sản phẩm: đổi tồn kho đi qua API điều chỉnh (có lý do + lịch sử), không ghi đè trực tiếp.
  const stockChange = isNew ? 0 : Number(form.quantity) - (product.availableQuantity ?? 0);

  const save = useAdminMutation(async ({ body, change, reason }) => {
    if (isNew) return adminApi.createProduct(body);
    await adminApi.updateProduct(product.id, body);
    if (change) await adminApi.adjustInventory(product.id, { change, reason });
  }, isNew ? "Đã thêm sản phẩm" : "Đã lưu sản phẩm");

  const validate = () => {
    const e = {};
    if (!form.sku.trim()) e.sku = "Bắt buộc.";
    if (!form.name.trim()) e.name = "Bắt buộc.";
    if (!form.brand.trim()) e.brand = "Bắt buộc.";
    if (!(Number(form.price) > 0)) e.price = "Giá phải > 0.";
    if (!/^\d+$/.test(String(form.quantity).trim())) e.quantity = "Phải là số nguyên ≥ 0.";
    else if (stockChange !== 0 && !form.stockReason.trim()) e.stockReason = "Nhập lý do khi đổi tồn kho.";
    const missing = (REQUIRED_SPECS[form.category] || []).filter((k) => !specs.find((s) => s.k === k && s.v.trim()));
    if (missing.length) e.specs = `Thiếu thông số tương thích: ${missing.map((k) => SPEC_LABELS[k] || k).join(", ")}.`;
    const keys = specs.map((s) => s.k.trim()).filter(Boolean);
    if (new Set(keys).size !== keys.length) e.specs = "Các khóa thông số không được trùng nhau.";
    if (!categories.some((c) => c.code === form.category)) e.category = "Vui lòng chọn danh mục hợp lệ.";
    setErrors(e);
    return !Object.keys(e).length;
  };

  const submit = () => {
    if (!validate()) return;
    const specifications = Object.fromEntries(specs.filter((s) => s.k.trim()).map((s) => [s.k.trim(), parseValue(s.v.trim())]));
    // Khớp CreateProductRequest / UpdateProductRequest (categoryId là UUID; sku chỉ gửi khi tạo mới)
    const body = {
      name: form.name.trim(),
      brand: form.brand.trim(),
      description: form.description,
      price: Number(form.price),
      imageUrl: form.imageUrl || null,
      categoryId: categories.find((c) => c.code === form.category)?.id,
      specifications,
    };
    if (isNew) Object.assign(body, { sku: form.sku.trim(), quantity: Number(form.quantity) });
    save.mutate({ body, change: stockChange, reason: form.stockReason.trim() }, { onSuccess: onClose });
  };

  const set = (k) => (e) => setForm({ ...form, [k]: e.target.value });

  return (
    <Drawer
      open
      onClose={onClose}
      width={640}
      title={isNew ? "Thêm sản phẩm" : `Sửa: ${product.name}`}
      subtitle="Thông số tương thích bắt buộc được dùng bởi PC Builder"
      footer={
        <>
          <Button variant="secondary" onClick={onClose}>
            Hủy
          </Button>
          <Button onClick={submit} loading={save.isPending}>
            {isNew ? "Tạo sản phẩm" : "Lưu thay đổi"}
          </Button>
        </>
      }
    >
      {Object.keys(errors).length > 0 && (
        <Alert tone="error" title={`${Object.keys(errors).length} lỗi cần sửa`} className={styles.full}>
          {errors.specs || "Kiểm tra các trường được đánh dấu đỏ."}
        </Alert>
      )}
      <div className={styles.formGrid} style={{ marginTop: 16 }}>
        <Input label="Tên sản phẩm" required value={form.name} onChange={set("name")} error={errors.name} className={styles.full} />
        <Input label="SKU" required value={form.sku} onChange={set("sku")} error={errors.sku} disabled={!isNew} hint={!isNew ? "SKU không thể thay đổi" : undefined} />
        <Input label="Hãng" required value={form.brand} onChange={set("brand")} error={errors.brand} />
        <Select
          label="Danh mục"
          value={form.category}
          error={errors.category}
          onChange={(e) => {
            const category = e.target.value;
            setForm({ ...form, category });
            if (isNew) setSpecs((REQUIRED_SPECS[category] || []).map((k) => ({ k, v: "" })));
          }}
          options={categories.map((c) => ({ value: c.code, label: c.name }))}
        />
        <Input label="Giá (đ)" required inputMode="numeric" value={form.price} onChange={set("price")} error={errors.price} />
        <Input
          label="Tồn kho"
          inputMode="numeric"
          value={form.quantity}
          onChange={set("quantity")}
          error={errors.quantity}
          hint={isNew || stockChange === 0 ? undefined : `Hiện có ${product.availableQuantity} → ${stockChange > 0 ? "+" : ""}${stockChange}`}
        />
        <Input label="URL ảnh" value={form.imageUrl} onChange={set("imageUrl")} />
        {!isNew && stockChange !== 0 && (
          <Input
            label="Lý do đổi tồn kho"
            required
            value={form.stockReason}
            onChange={set("stockReason")}
            error={errors.stockReason}
            placeholder="Nhập hàng, kiểm kê, hàng lỗi..."
            className={styles.full}
          />
        )}
        <Textarea label="Mô tả" value={form.description} onChange={set("description")} className={styles.full} />
      </div>

      <h3 className="h3" style={{ margin: "24px 0 8px" }}>
        Thông số kỹ thuật
      </h3>
      <p className="caption text-tertiary" style={{ marginBottom: 12 }}>
        Mảng nhập dạng “ATX, mATX”. Thông số có dấu * là bắt buộc cho kiểm tra tương thích.
      </p>
      <div className={styles.stack}>
        {specs.map((s, i) => (
          <div key={i} className={styles.specRow}>
            <Input
              label={i === 0 ? "Khóa" : undefined}
              value={s.k}
              placeholder="socket"
              onChange={(e) => setSpecs(specs.map((x, j) => (j === i ? { ...x, k: e.target.value } : x)))}
              hint={(REQUIRED_SPECS[form.category] || []).includes(s.k) ? `* ${SPEC_LABELS[s.k] || ""}` : SPEC_LABELS[s.k]}
            />
            <Input label={i === 0 ? "Giá trị" : undefined} value={s.v} placeholder="AM5" onChange={(e) => setSpecs(specs.map((x, j) => (j === i ? { ...x, v: e.target.value } : x)))} />
            <button className={styles.iconBtn} onClick={() => setSpecs(specs.filter((_, j) => j !== i))} aria-label="Xóa thông số">
              <Icon name="trash" size={16} />
            </button>
          </div>
        ))}
        <div>
          <Button variant="ghost" icon="plus" onClick={() => setSpecs([...specs, { k: "", v: "" }])}>
            Thêm thông số
          </Button>
        </div>
      </div>
    </Drawer>
  );
}
