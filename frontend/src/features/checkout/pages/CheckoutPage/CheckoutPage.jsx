import { useEffect, useMemo, useState } from "react";
import { useNavigate } from "react-router-dom";
import { useQueryClient } from "@tanstack/react-query";
import Icon from "../../../../components/ui/Icon/Icon";
import Button from "../../../../components/ui/Button/Button";
import Badge from "../../../../components/ui/Badge/Badge";
import Checkbox from "../../../../components/ui/Checkbox/Checkbox";
import Input from "../../../../components/ui/Input/Input";
import Modal from "../../../../components/ui/Modal/Modal";
import { Alert, ProductImage } from "../../../../components/ui/misc/misc";
import { PageLoader } from "../../../../components/ui/Spinner/Spinner";
import { orderApi } from "../../../../api/orderApi";
import { USE_MOCK } from "../../../../api/httpClient";
import { useAuth } from "../../../auth/AuthContext";
import { useAllProducts } from "../../../catalog/hooks/useCatalog";
import { CART_KEY, useCart } from "../../../cart/hooks/useCart";
import { useAddresses, useAddressActions, useProfile } from "../../../account/hooks/useAccount";
import AddressForm, { EMPTY_ADDRESS, formatAddress, validateAddress } from "../../../account/components/AddressForm/AddressForm";
import OrderSummary from "../../../cart/components/OrderSummary/OrderSummary";
import { formatVnd } from "../../../../utils/format";
import styles from "../../components/Checkout.module.css";

const STEPS = ["Thông tin", "Giao hàng", "Thanh toán", "Xác nhận"];

/** TODO(backend): hiện backend chỉ nhận paymentMethod = "COD" và chưa tính phí giao hàng. */
const SHIPPING = [
  { id: "STANDARD", label: "Giao tiêu chuẩn", desc: "2–4 ngày làm việc", fee: 0 },
  { id: "EXPRESS", label: "Giao nhanh trong 2 giờ", desc: "Chỉ nội thành TP.HCM · sắp ra mắt", fee: 60000, disabled: true },
  { id: "PICKUP", label: "Nhận tại cửa hàng", desc: "Sẵn hàng sau 1 giờ · sắp ra mắt", fee: 0, disabled: true },
];
const PAYMENTS = [
  { id: "COD", label: "Thanh toán khi nhận hàng (COD)", desc: "Trả tiền mặt hoặc chuyển khoản khi nhận hàng" },
  { id: "VNPAY", label: "VNPay (ATM / Visa / QR)", desc: "Sắp ra mắt", disabled: true },
  { id: "MOMO", label: "Ví MoMo", desc: "Sắp ra mắt", disabled: true },
];

function StepCard({ index, step, title, summary, onEdit, children }) {
  const done = step > index;
  const active = step === index;
  return (
    <section className={`${styles.step} ${active ? styles.stepActive : ""} ${!active && !done ? styles.stepLocked : ""}`}>
      <header className={styles.stepHead}>
        <span className={`${styles.stepNum} ${done ? styles.stepNumDone : active ? styles.stepNumActive : ""}`}>{done ? <Icon name="check" size={14} /> : index + 1}</span>
        <h2 className="h3">
          {index + 1}. {title}
        </h2>
        {done && onEdit && (
          <button className={styles.edit} onClick={onEdit}>
            Sửa
          </button>
        )}
      </header>
      {done && summary && <p className={styles.stepSummary}>{summary}</p>}
      {active && <div className={styles.stepBody}>{children}</div>}
    </section>
  );
}

function OptionCard({ checked, disabled, onChange, title, desc, right, name }) {
  return (
    <label className={`${styles.option} ${checked ? styles.optionChecked : ""} ${disabled ? styles.optionDisabled : ""}`}>
      <input type="radio" name={name} className="sr-only" checked={checked} onChange={onChange} disabled={disabled} />
      <span className={styles.radio} />
      <span className={styles.optionText}>
        <strong>{title}</strong>
        <span>{desc}</span>
      </span>
      {right && <span className={styles.optionRight}>{right}</span>}
    </label>
  );
}

/** CHK-01 Checkout 4 bước (Information / Delivery / Payment / Review) + modal giá & tồn kho thay đổi + lỗi thanh toán. */
export default function CheckoutPage() {
  const navigate = useNavigate();
  const qc = useQueryClient();
  const { user } = useAuth();
  const { data: cart, isLoading } = useCart();
  const { data: products = [] } = useAllProducts();
  const { data: mockProfile } = useProfile(USE_MOCK);
  const profile = USE_MOCK ? mockProfile : user;
  const { data: addresses = [] } = useAddresses(USE_MOCK);
  const { create: createAddress } = useAddressActions();

  const [step, setStep] = useState(0);
  const [contact, setContact] = useState({ fullName: "", phone: "", email: "" });
  const [contactErr, setContactErr] = useState({});
  const [addressId, setAddressId] = useState(null);
  const [newAddress, setNewAddress] = useState(null);
  const [shipping, setShipping] = useState("STANDARD");
  const [payment, setPayment] = useState("COD");
  const [agree, setAgree] = useState(false);
  const [confirmedTotal, setConfirmedTotal] = useState(null);
  const [changes, setChanges] = useState(null); // {items, total}
  const [placing, setPlacing] = useState(false);
  const [placeError, setPlaceError] = useState("");
  const [addressErrors, setAddressErrors] = useState({});
  const [checkedAt, setCheckedAt] = useState(null);

  useEffect(() => {
    if (profile) setContact((c) => ({ fullName: c.fullName || profile.fullName, phone: c.phone || profile.phone || "", email: profile.email }));
  }, [profile]);
  useEffect(() => {
    if (!addressId && addresses.length) setAddressId((addresses.find((a) => a.isDefault) || addresses[0]).id);
    if (!addresses.length && newAddress === null) setNewAddress({ ...EMPTY_ADDRESS, recipientName: profile?.fullName || "", phone: profile?.phone || "" });
  }, [addresses, addressId, newAddress, profile]);
  useEffect(() => {
    if (cart && confirmedTotal === null) {
      setConfirmedTotal(cart.total);
      setCheckedAt(new Date());
    }
  }, [cart, confirmedTotal]);

  const ship = SHIPPING.find((s) => s.id === shipping);
  const address = useMemo(() => (newAddress && !addressId ? newAddress : addresses.find((a) => a.id === addressId)), [newAddress, addressId, addresses]);

  if (isLoading) return <PageLoader />;
  if (!cart?.items?.length)
    return (
      <div className={styles.page}>
        <Alert tone="info" title="Giỏ hàng trống" action={<Button size="sm" to="/products">Mua sắm</Button>}>
          Thêm sản phẩm vào giỏ trước khi thanh toán.
        </Alert>
      </div>
    );

  const count = cart.items.reduce((s, i) => s + i.quantity, 0);

  const submitContact = () => {
    const e = {};
    if (!contact.fullName.trim()) e.fullName = "Nhập họ tên.";
    if (!/^(0|\+84)\d{9,10}$/.test(contact.phone.replace(/\s/g, ""))) e.phone = "Số điện thoại không hợp lệ.";
    setContactErr(e);
    if (!Object.keys(e).length) setStep(1);
  };

  const submitDelivery = async () => {
    if (!addressId) {
      const errors = validateAddress(newAddress || {});
      setAddressErrors(errors);
      if (Object.keys(errors).length) return;
      if (USE_MOCK) {
        const saved = await createAddress.mutateAsync({ ...newAddress, label: newAddress.label || "Địa chỉ giao hàng" });
        setAddressId(saved.id);
        setNewAddress(null);
      }
    }
    setStep(2);
  };

  /** Kiểm tra lại giá + tồn kho ngay trước khi đặt (API /checkout/previews). */
  const revalidate = async () => {
    const preview = await orderApi.preview();
    setCheckedAt(new Date());
    const before = Object.fromEntries(cart.items.map((i) => [i.productId, i]));
    const diffs = preview.items
      .map((i) => {
        const b = before[i.productId];
        if (!i.available) return { ...i, kind: "stock", text: `Chỉ còn ${i.availableQuantity} – bạn đặt ${i.quantity}` };
        if (b && b.price !== i.price) return { ...i, kind: "price", text: `Giá ${formatVnd(b.price)} → ${formatVnd(i.price)} (${i.price > b.price ? "+" : "−"}${formatVnd(Math.abs(i.price - b.price))})` };
        return null;
      })
      .filter(Boolean);
    if (diffs.length || preview.total !== confirmedTotal) {
      setChanges({ items: diffs, total: preview.total });
      qc.setQueryData(CART_KEY, { items: preview.items, total: preview.total });
      return false;
    }
    return true;
  };

  const placeOrder = async () => {
    setPlaceError("");
    setPlacing(true);
    try {
      if (!(await revalidate())) return;
      const order = await orderApi.place({
        shippingAddress: { recipientName: address.recipientName, phone: address.phone, street: address.street, ward: address.ward, province: address.province },
        paymentMethod: payment,
        confirmedTotal,
      });
      qc.setQueryData(CART_KEY, { items: [], total: 0 });
      qc.invalidateQueries({ queryKey: ["orders"] });
      navigate(`/checkout/result/${order.orderId}`, { replace: true, state: { order } });
    } catch (e) {
      if (e.status === 409) await revalidate();
      else setPlaceError(e.message);
    } finally {
      setPlacing(false);
    }
  };

  return (
    <div className={styles.page}>
      <ol className={styles.progress}>
        {STEPS.map((s, i) => (
          <li key={s} className={i < step ? styles.progressDone : i === step ? styles.progressActive : ""}>
            <span>{i < step ? <Icon name="check" size={14} /> : i + 1}</span>
            {s}
          </li>
        ))}
      </ol>

      <div className={styles.layout}>
        <div className={styles.steps}>
          <StepCard index={0} step={step} title="Thông tin người nhận" summary={`${contact.fullName} · ${contact.phone} · ${contact.email}`} onEdit={() => setStep(0)}>
            <div className={styles.grid2}>
              <Input label="Họ và tên" value={contact.fullName} onChange={(e) => setContact({ ...contact, fullName: e.target.value })} error={contactErr.fullName} required />
              <Input label="Số điện thoại" value={contact.phone} onChange={(e) => setContact({ ...contact, phone: e.target.value })} error={contactErr.phone} required />
            </div>
            <Input label="Email nhận xác nhận" value={contact.email || user?.email || ""} disabled />
            <div>
              <Button onClick={submitContact}>Tiếp tục: Giao hàng</Button>
            </div>
          </StepCard>

          <StepCard
            index={1}
            step={step}
            title="Giao hàng"
            summary={address ? `${formatAddress(address)} · ${ship.label} (${ship.desc.split(" · ")[0]}) · ${ship.fee ? formatVnd(ship.fee) : "Miễn phí"}` : ""}
            onEdit={() => setStep(1)}
          >
            <p className={styles.label}>Địa chỉ nhận hàng</p>
            {addresses.map((a) => (
              <OptionCard
                key={a.id}
                name="address"
                checked={addressId === a.id}
                onChange={() => {
                  setAddressId(a.id);
                  setNewAddress(null);
                }}
                title={`${a.label ? `${a.label} · ` : ""}${a.recipientName} · ${a.phone}`}
                desc={formatAddress(a)}
                right={a.isDefault ? "Mặc định" : null}
              />
            ))}
            {newAddress ? (
              <div className={styles.newAddress}>
                <AddressForm value={newAddress} onChange={setNewAddress} errors={addressErrors} showDefault={false} />
              </div>
            ) : (
              <button
                className={styles.addLink}
                onClick={() => {
                  setAddressId(null);
                  setNewAddress({ ...EMPTY_ADDRESS, recipientName: contact.fullName, phone: contact.phone });
                }}
              >
                + Thêm địa chỉ mới
              </button>
            )}
            <p className={styles.label}>Phương thức giao hàng</p>
            {SHIPPING.map((s) => (
              <OptionCard key={s.id} name="shipping" checked={shipping === s.id} disabled={s.disabled} onChange={() => setShipping(s.id)} title={s.label} desc={s.desc} right={s.fee ? formatVnd(s.fee) : "Miễn phí"} />
            ))}
            <div>
              <Button onClick={submitDelivery} loading={createAddress.isPending}>
                Tiếp tục: Thanh toán
              </Button>
            </div>
          </StepCard>

          <StepCard index={2} step={step} title="Phương thức thanh toán" summary={PAYMENTS.find((p) => p.id === payment)?.label} onEdit={() => setStep(2)}>
            {PAYMENTS.map((p) => (
              <OptionCard key={p.id} name="payment" checked={payment === p.id} disabled={p.disabled} onChange={() => setPayment(p.id)} title={p.label} desc={p.desc} right={<ProductImage size={36} iconSize={18} />} />
            ))}
            <div>
              <Button onClick={() => setStep(3)}>Tiếp tục: Xác nhận đơn</Button>
            </div>
          </StepCard>

          <StepCard index={3} step={step} title="Xác nhận đơn hàng">
            {placeError && (
              <Alert tone="error" title="Đặt hàng không thành công" action={<Button size="sm" variant="secondary" onClick={placeOrder}>Thử lại</Button>}>
                {placeError} Bạn có thể thử lại hoặc đổi phương thức thanh toán.
              </Alert>
            )}
            <dl className={styles.review}>
              <dt>Người nhận</dt>
              <dd>
                {address?.recipientName} · {address?.phone}
              </dd>
              <dt>Giao tới</dt>
              <dd>
                {address && formatAddress(address)} · {ship.label}
              </dd>
              <dt>Thanh toán</dt>
              <dd>{PAYMENTS.find((p) => p.id === payment)?.label}</dd>
            </dl>
            <Alert tone="success">Giá, tồn kho và tương thích sẽ được kiểm tra lại ngay khi bạn bấm đặt hàng.</Alert>
            <Checkbox label="Tôi đồng ý với Điều khoản mua hàng & Chính sách đổi trả" checked={agree} onChange={() => setAgree((a) => !a)} />
            <div>
              <Button size="lg" disabled={!agree} loading={placing} onClick={placeOrder}>
                Đặt hàng · {formatVnd(confirmedTotal + ship.fee)}
              </Button>
            </div>
          </StepCard>
        </div>

        <OrderSummary title={`Đơn hàng (${count})`} subtotal={cart.total} shippingFee={step >= 1 ? ship.fee : null}>
          <ul className={styles.summaryItems}>
            {cart.items.map((i) => (
              <li key={i.productId}>
                <ProductImage src={products.find((p) => p.id === i.productId)?.imageUrl} productId={i.productId} alt={i.name} size={32} iconSize={16} />
                <span>
                  {i.name} ×{i.quantity}
                </span>
                <strong>{formatVnd(i.subtotal)}</strong>
              </li>
            ))}
          </ul>
          {checkedAt && <Badge status="success">Đã kiểm tra lại giá & tồn kho lúc {checkedAt.toLocaleTimeString("vi-VN", { hour: "2-digit", minute: "2-digit" })}</Badge>}
        </OrderSummary>
      </div>

      <Modal
        open={!!changes}
        onClose={() => setChanges(null)}
        title="Đơn hàng có thay đổi"
        icon="alert"
        tone="warning"
        width={560}
        footer={
          <>
            <Button variant="secondary" onClick={() => navigate("/cart")}>
              Quay lại giỏ hàng
            </Button>
            <Button
              disabled={changes?.items.some((i) => i.kind === "stock")}
              onClick={() => {
                setConfirmedTotal(changes.total);
                setChanges(null);
              }}
            >
              Đồng ý & tiếp tục
            </Button>
          </>
        }
      >
        <p className="body-sm">Trong lúc bạn thanh toán, một số sản phẩm đã thay đổi. Vui lòng xem lại trước khi đặt hàng.</p>
        <ul className={styles.changes}>
          {changes?.items.map((i) => (
            <li key={i.productId}>
              <ProductImage src={products.find((p) => p.id === i.productId)?.imageUrl} productId={i.productId} alt={i.name} size={36} iconSize={18} />
              <span>
                <strong>{i.name}</strong>
                <span className="caption">{i.text}</span>
              </span>
              {i.kind === "price" ? <Badge status="warning">Giá thay đổi</Badge> : <Badge status="error">Thiếu hàng</Badge>}
            </li>
          ))}
        </ul>
        <p className={styles.newTotal}>
          Tổng mới <strong>{changes && formatVnd(changes.total)}</strong>
        </p>
        {changes?.items.some((i) => i.kind === "stock") && <p className="caption" style={{ color: "var(--color-status-error)" }}>Hãy cập nhật số lượng trong giỏ hàng trước khi tiếp tục.</p>}
      </Modal>
    </div>
  );
}
