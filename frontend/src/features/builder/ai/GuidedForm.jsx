import { useState } from "react";
import Icon from "../../../components/ui/Icon/Icon";
import Button from "../../../components/ui/Button/Button";
import { Chip } from "../../../components/ui/misc/misc";
import { formatVnd } from "../../../utils/format";
import { PURPOSES } from "./parsePrompt";
import styles from "./AiBuilder.module.css";

const PURPOSE_ICONS = { GAMING: "game", WORKSTATION: "pen", DEV: "code", OFFICE: "monitor", STREAMING: "video", AI: "brain" };
const STEPS = ["Mục đích", "Ngân sách", "Ưu tiên", "Linh kiện đã có"];
const PRIORITIES = ["Chạy êm", "Nhỏ gọn", "RGB", "Dễ nâng cấp", "Tiết kiệm điện"];
const OWNED = ["Màn hình", "SSD", "Case", "Nguồn", "Bàn phím/chuột"];

/** BLD-02 Guided Form (fallback khi AI lỗi) — 4 bước, kết quả là constraints như khi chat. */
export default function GuidedForm({ initial, onSubmit, onCancel }) {
  const [step, setStep] = useState(0);
  const [c, setC] = useState({ ...initial, purposes: initial.purpose ? [initial.purpose] : [], budget: initial.budget || 25_000_000 });
  const toggle = (key, v, max = 99) =>
    setC((x) => {
      const list = x[key].includes(v) ? x[key].filter((i) => i !== v) : x[key].length < max ? [...x[key], v] : x[key];
      return { ...x, [key]: list };
    });

  const next = () => {
    if (step < STEPS.length - 1) setStep(step + 1);
    else onSubmit({ ...c, purpose: c.purposes[0] || "GAMING" });
  };

  return (
    <div className={styles.guided}>
      <h1 className="h1">Build theo nhu cầu</h1>
      <ol className={styles.stepper}>
        {STEPS.map((s, i) => (
          <li key={s} className={i === step ? styles.stepActive : i < step ? styles.stepDone : ""}>
            <span>{i < step ? <Icon name="check" size={14} /> : i + 1}</span>
            {s}
          </li>
        ))}
      </ol>
      <div className={styles.guidedCard}>
        {step === 0 && (
          <>
            <h2 className="h2">Bạn dùng máy chủ yếu để làm gì?</h2>
            <p className="body-sm text-secondary">Chọn tối đa 2 mục đích.</p>
            <div className={styles.purposeGrid}>
              {Object.entries(PURPOSES).map(([k, label]) => (
                <button key={k} className={`${styles.purpose} ${c.purposes.includes(k) ? styles.purposeActive : ""}`} onClick={() => toggle("purposes", k, 2)}>
                  <Icon name={PURPOSE_ICONS[k]} size={22} />
                  {label}
                  {c.purposes.includes(k) && <Icon name="check" size={18} className={styles.purposeCheck} />}
                </button>
              ))}
            </div>
            {c.purposes.includes("GAMING") && (
              <>
                <p className={styles.subQ}>Bạn chơi ở độ phân giải nào?</p>
                <div className={styles.segment}>
                  {["1080p", "1440p", "4K", "Chưa rõ"].map((r) => (
                    <button key={r} className={c.resolution === r ? styles.segmentActive : ""} onClick={() => setC({ ...c, resolution: r })}>
                      {r}
                    </button>
                  ))}
                </div>
              </>
            )}
          </>
        )}
        {step === 1 && (
          <>
            <h2 className="h2">Ngân sách của bạn?</h2>
            <p className="body-sm text-secondary">AI sẽ chọn cấu hình trong khoảng ±5%.</p>
            <input type="range" min={8_000_000} max={80_000_000} step={1_000_000} value={c.budget} onChange={(e) => setC({ ...c, budget: Number(e.target.value) })} className={styles.range} />
            <div className={styles.budgetRow}>
              <strong className="h2">{formatVnd(c.budget)}</strong>
              <input inputMode="numeric" value={c.budget} onChange={(e) => setC({ ...c, budget: Number(e.target.value.replace(/\D/g, "")) || 0 })} />
            </div>
          </>
        )}
        {step === 2 && (
          <>
            <h2 className="h2">Bạn ưu tiên điều gì?</h2>
            <div className={styles.chipRow}>
              {PRIORITIES.map((p) => (
                <Chip key={p} active={c.priorities.includes(p)} onClick={() => toggle("priorities", p)}>
                  {p}
                </Chip>
              ))}
            </div>
            <p className={styles.subQ}>Hãng CPU ưa thích</p>
            <div className={styles.segment}>
              {["AMD", "Intel", null].map((b) => (
                <button key={b || "any"} className={c.cpuBrand === b ? styles.segmentActive : ""} onClick={() => setC({ ...c, cpuBrand: b })}>
                  {b || "Không quan trọng"}
                </button>
              ))}
            </div>
          </>
        )}
        {step === 3 && (
          <>
            <h2 className="h2">Bạn đã có sẵn linh kiện nào?</h2>
            <div className={styles.chipRow}>
              {OWNED.map((p) => (
                <Chip key={p} active={c.owned.includes(p)} onClick={() => toggle("owned", p)}>
                  {p}
                </Chip>
              ))}
            </div>
            <p className="caption text-tertiary">Bỏ trống nếu chưa có gì.</p>
          </>
        )}
        <div className={styles.guidedFoot}>
          <Button variant="ghost" onClick={() => (step ? setStep(step - 1) : onCancel())}>
            ← {step ? "Quay lại" : "Về chat AI"}
          </Button>
          <span className="caption text-tertiary">
            Bước {step + 1}/{STEPS.length}
          </span>
          <Button onClick={next} disabled={step === 0 && !c.purposes.length}>
            {step < STEPS.length - 1 ? `Tiếp tục: ${STEPS[step + 1]} →` : "Tạo build →"}
          </Button>
        </div>
      </div>
    </div>
  );
}
