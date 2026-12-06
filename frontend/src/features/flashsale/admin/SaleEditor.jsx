import { useState } from "react";
import { useNavigate } from "react-router-dom";
import Button from "../../../components/ui/Button/Button";
import Modal from "../../../components/ui/Modal/Modal";
import { useToast } from "../../../components/ui/Toast/ToastContext";
import { AdminPageHeader } from "../../../components/layout/AdminLayout/AdminLayout";
import { FlashSaleBanner, FlashSaleStripView } from "../components/FlashSale";
import SaleItemsEditor from "./SaleItemsEditor";
import { draftBody, lineError, localTime, when } from "./saleForm";
import { saleApi, useSaleChanged, useSaleList } from "./useAdminFlashSales";
import styles from "./adminSale.module.css";

const appearance = [
  ["badgeText", "Nhãn sale", 40], ["bannerTitle", "Tiêu đề banner", 160],
  ["bannerSubtitle", "Mô tả banner", 300], ["bannerImageUrl", "URL ảnh banner", 2048],
];
const base = "/admin/flash-sales";

function initialForm(data) {
  const s = data?.campaign;
  return { name: s?.name || "", startsAt: localTime(s?.startsAt || Date.now()),
    endsAt: localTime(s?.endsAt || Date.now() + 86400000), badgeText: data?.badgeText || "",
    bannerTitle: data?.bannerTitle || "", bannerSubtitle: data?.bannerSubtitle || "",
    bannerImageUrl: data?.bannerImageUrl || "", themeColor: data?.themeColor || "" };
}

export default function SaleEditor({ data }) {
  const id = data?.campaign.id;
  const [form, setForm] = useState(() => initialForm(data));
  const [items, setItems] = useState(() => data?.items || []);
  const [confirm, setConfirm] = useState("");
  const [busy, setBusy] = useState(false);
  const [error, setError] = useState("");
  const { data: published = [] } = useSaleList("PUBLISHED");
  const changed = useSaleChanged();
  const toast = useToast();
  const navigate = useNavigate();
  const body = draftBody(form, items, data?.campaign);
  const overlap = published.find(s => s.id !== id && Date.parse(s.startsAt) < Date.parse(body.endsAt) &&
    Date.parse(body.startsAt) < Date.parse(s.endsAt));
  const invalid = !body.name ? "Hãy nhập tên chiến dịch." :
    !body.startsAt || !body.endsAt || Date.parse(body.startsAt) >= Date.parse(body.endsAt) ? "Giờ kết thúc phải sau giờ bắt đầu." :
    form.themeColor && !/^#[0-9a-f]{6}$/i.test(form.themeColor) ? "Màu chủ đạo cần có dạng #RRGGBB." :
    items.some(lineError) ? "Hãy sửa các dòng sản phẩm được đánh dấu." : "";
  const publishIssue = !items.length ? "Cần ít nhất một sản phẩm để công bố." :
    Date.parse(body.endsAt) <= Date.now() ? "Chiến dịch đã quá giờ kết thúc." : "";
  const preview = { ...body, name: body.name || "Tên chiến dịch" };
  const field = (key, title, props = {}) => <label className={styles.field} key={key}>{title}
    <input className={styles.input} {...props} value={form[key]} onChange={e => setForm({ ...form, [key]: e.target.value })} /></label>;

  async function submit(action) {
    setConfirm("");
    setError("");
    if (["save", "publish"].includes(action) && (invalid || (action === "publish" && publishIssue))) {
      setError(invalid || publishIssue);
      return;
    }
    setBusy(true);
    let savedId = id;
    try {
      if (action === "cancel") {
        changed(await saleApi.act(id, "cancel"), true);
        toast.success("Đã hủy bản nháp.");
        return;
      }
      if (action === "delete") {
        await saleApi.act(id, "delete");
        changed();
        toast.success("Đã xóa bản nháp.");
        navigate(base, { replace: true });
        return;
      }
      const saved = await saleApi.save(id, body);
      savedId = saved.campaign.id;
      changed(saved);
      if (action === "publish") changed(await saleApi.act(savedId, "publish"), true);
      toast.success(action === "publish" ? "Đã công bố chiến dịch." : "Đã lưu bản nháp.");
      navigate(base + "/" + savedId, { replace: true });
    } catch (e) {
      setError(e.message);
      if (!id && savedId) {
        toast.error("Đã lưu nháp. " + e.message);
        navigate(base + "/" + savedId, { replace: true });
      }
    } finally { setBusy(false); }
  }

  return <>
    <AdminPageHeader title={id ? "Sửa bản nháp" : "Tạo chiến dịch"} actions={<Button variant="secondary" to={base}>Danh sách chiến dịch</Button>} />
    <fieldset className={styles.editor} disabled={busy}>
      <section className={styles.card}><h2>Thông tin và lịch chạy</h2>
        {field("name", "Tên chiến dịch", { maxLength: 120, required: true })}
        <div className={styles.pair}>{field("startsAt", "Bắt đầu (giờ Việt Nam)", { type: "datetime-local" })}
          {field("endsAt", "Kết thúc (giờ Việt Nam)", { type: "datetime-local" })}</div>
        {overlap && <p className={styles.warn}>Lịch trùng với “{overlap.name}” ({when(overlap.startsAt)} – {when(overlap.endsAt)}). Bạn vẫn có thể lưu nháp.</p>}
      </section>
      <section className={styles.card}><h2>Giao diện cửa hàng</h2>
        <div className={styles.pair}>{appearance.map(([key, title, maxLength]) => field(key, title, { maxLength }))}</div>
        <div className={styles.tools}>{field("themeColor", "Màu chủ đạo", { placeholder: "#E53935", maxLength: 7 })}
          {["#E53935", "#B45309", "#166534", "#4338CA"].map(color => <button type="button" key={color}
            className={styles.swatch} aria-label={"Dùng màu " + color} style={{ background: color }}
            onClick={() => setForm({ ...form, themeColor: color })} />)}</div>
        <h3>Xem trước</h3><div className={styles.preview} inert={true}>
          <FlashSaleStripView sale={preview} /><FlashSaleBanner sale={preview} />
        </div>
      </section>
      <SaleItemsEditor items={items} setItems={setItems} />
      <div className={styles.sticky}>
        {error && <p role="alert" className={styles.error}>{error}</p>}
        <div className={styles.heading}>
          {id && <div className={styles.tools}><Button variant="ghost" onClick={() => setConfirm("delete")}>Xóa nháp</Button>
            <Button variant="ghost" onClick={() => setConfirm("cancel")}>Hủy chiến dịch</Button></div>}
          <div className={styles.actions}><Button variant="secondary" onClick={() => submit("save")}>Lưu nháp</Button>
            <Button onClick={() => invalid || publishIssue ? setError(invalid || publishIssue) : setConfirm("publish")}>Công bố</Button></div>
        </div>
      </div>
    </fieldset>
    <Modal open={!!confirm} title={{ delete: "Xóa bản nháp?", cancel: "Hủy chiến dịch?", publish: "Công bố chiến dịch?" }[confirm]} onClose={() => setConfirm("")}
      footer={<><Button variant="secondary" onClick={() => setConfirm("")}>Quay lại</Button>
        <Button onClick={() => submit(confirm)}>{{ delete: "Xóa nháp", cancel: "Xác nhận hủy", publish: "Xác nhận công bố" }[confirm]}</Button></>}>
      <strong>{form.name}</strong>
      {confirm === "publish" && <><p>{when(body.startsAt)} – {when(body.endsAt)} (giờ Việt Nam)</p>
        <p>{items.length} sản phẩm · {items.reduce((n, i) => n + Number(i.quota), 0)} suất</p>
        <p>Sau khi công bố, giá sale và danh sách sản phẩm sẽ được khóa.</p>
        {overlap && <p className={styles.warn}>Trùng lịch với “{overlap.name}”.</p>}</>}
    </Modal>
  </>;
}
