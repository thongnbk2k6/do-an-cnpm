import { useEffect, useRef, useState } from "react";
import { NavLink, useNavigate, useSearchParams } from "react-router-dom";
import Icon from "../../../../components/ui/Icon/Icon";
import Button from "../../../../components/ui/Button/Button";
import Badge from "../../../../components/ui/Badge/Badge";
import Spinner from "../../../../components/ui/Spinner/Spinner";
import { Alert, Chip } from "../../../../components/ui/misc/misc";
import { useToast } from "../../../../components/ui/Toast/ToastContext";
import { aiBuildApi, buildApi } from "../../../../api/buildApi";
import { useAuth } from "../../../auth/AuthContext";
import { CATEGORY_META } from "../../../../utils/constants";
import { formatVnd } from "../../../../utils/format";
import { currentBuildStore } from "../../hooks/useBuilder";
import { saveGuestDraft } from "../../hooks/useWorkingBuild";
import { EMPTY_CONSTRAINTS, constraintRows, describe, missingInfo, parsePrompt } from "../../ai/parsePrompt";
import { fromApiConstraints, toApiConstraints } from "../../ai/aiMapping";
import GuidedForm from "../../ai/GuidedForm";
import styles from "../../ai/AiBuilder.module.css";

const SUGGESTIONS = ["PC gaming 1440p khoảng 25 triệu, chạy êm, thích AMD", "PC đồ họa/render 40 triệu", "PC văn phòng nhỏ gọn 12 triệu", "Nâng cấp từ máy cũ i5-9400F"];
const STAGES = ["Trích xuất yêu cầu", "Chọn sản phẩm còn hàng", "Kiểm tra tương thích"];

/**
 * BLD-02 Build with AI: Start (empty) → Extracting (POST /ai/constraints) → Confirm constraints
 * → Generating (POST /ai/builds) → Generated build | AI error/timeout → Guided Form (fallback).
 * Gõ "#error" trong câu để giả lập AI lỗi khi chạy mock.
 */
export default function AiBuilderPage() {
  const [params] = useSearchParams();
  const navigate = useNavigate();
  const toast = useToast();
  const { isAuthenticated } = useAuth();
  const [mode, setMode] = useState("chat"); // chat | form
  const [messages, setMessages] = useState([]);
  const [input, setInput] = useState("");
  const [constraints, setConstraints] = useState(EMPTY_CONSTRAINTS);
  const [status, setStatus] = useState("idle"); // idle | extracting | confirm | generating | done | error
  const [stage, setStage] = useState(0);
  const [result, setResult] = useState(null);
  const [applying, setApplying] = useState(false);
  const endRef = useRef(null);
  const busy = status === "extracting" || status === "generating";
  const started = useRef(false);

  // Không return kết quả của scrollIntoView (có thể là Promise) để React không coi nó là hàm cleanup.
  useEffect(() => {
    endRef.current?.scrollIntoView({ behavior: "smooth", block: "end" });
  }, [messages, status]);

  const push = (m) => setMessages((list) => [...list, { id: Date.now() + Math.random(), ...m }]);

  /** Gửi câu cho backend trích ràng buộc (AI-02). `base` = ràng buộc lượt trước, dùng cho hỏi thêm / tinh chỉnh. */
  const send = async (text, base = constraints) => {
    const t = text.trim();
    if (!t || busy) return;
    push({ role: "user", text: t.replace("#error", "").trim() });
    setInput("");
    setStatus("extracting");
    let res;
    try {
      res = await aiBuildApi.extract(t, base === EMPTY_CONSTRAINTS ? null : toApiConstraints(base));
    } catch {
      res = { status: "FALLBACK" };
    }
    if (res.status === "FALLBACK") {
      // FR-AI-06: giữ yêu cầu (đoán bằng regex để điền sẵn) và chuyển sang Guided Form
      setConstraints(parsePrompt(t.replace("#error", ""), base));
      setResult({ error: "AI đang tạm không khả dụng." });
      setStatus("error");
      setMode("form");
      return;
    }
    const next = fromApiConstraints(res.constraints, base);
    setConstraints(next);
    if (res.status === "NEEDS_INFO") {
      push({
        role: "ai",
        type: "question",
        text: res.question,
        chips: res.missing?.includes("budget") ? ["15 triệu", "25 triệu", "40 triệu"] : ["Chơi game", "Văn phòng", "Đồ họa"],
      });
      setStatus("idle");
      return;
    }
    push({ role: "ai", type: "confirm", text: `Mình hiểu là: ${describe(next)}. Bạn xác nhận để mình tạo build, hoặc sửa nếu chưa đúng.` });
    setStatus("confirm");
  };

  useEffect(() => {
    const p = params.get("prompt");
    if (p && !started.current) {
      started.current = true;
      send(p);
    }
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, []);

  const generate = async (c = constraints) => {
    setStatus("generating");
    setStage(0);
    const timer = setInterval(() => setStage((s) => Math.min(s + 1, STAGES.length - 1)), 600);
    const startedAt = performance.now();
    try {
      const data = await aiBuildApi.generate(toApiConstraints(c));
      setResult({ ...data, seconds: ((performance.now() - startedAt) / 1000).toFixed(1), name: `Build ${describe(c).split(",")[0] || "AI"}` });
      setStatus("done");
    } catch (e) {
      setResult({ error: e.message });
      setStatus("error");
    } finally {
      clearInterval(timer);
    }
  };

  const apply = async (target) => {
    if (!result?.items?.length) return;
    if (!isAuthenticated) {
      saveGuestDraft({ name: result.name, targetBudget: constraints.budget, items: Object.fromEntries(result.items.map((i) => [i.category, i.productId])) });
      navigate("/builder");
      return;
    }
    setApplying(true);
    try {
      let b = await buildApi.create({ name: result.name, targetBudget: constraints.budget });
      for (const i of result.items) b = await buildApi.selectItem(b.buildId, i.productId, i.quantity);
      currentBuildStore.set(b.buildId);
      toast.success("Đã lưu build do AI tạo");
      navigate(target === "review" ? `/builder/${b.buildId}/review` : `/builder?buildId=${b.buildId}`);
    } catch (e) {
      toast.error(e.message);
    } finally {
      setApplying(false);
    }
  };

  const reset = () => {
    setMessages([]);
    setConstraints(EMPTY_CONSTRAINTS);
    setStatus("idle");
    setResult(null);
  };

  const modeSwitch = (
    <div className={styles.modeSwitch}>
      <NavLink to="/builder" end>
        Thủ công
      </NavLink>
      <button className={mode === "chat" ? styles.modeActive : ""} onClick={() => setMode("chat")}>
        Build with AI
      </button>
      <button className={mode === "form" ? styles.modeActive : ""} onClick={() => setMode("form")}>
        Form từng bước
      </button>
    </div>
  );

  if (mode === "form")
    return (
      <div className={styles.page}>
        {status === "error" && (
          <Alert tone="warning" action={<Button variant="ghost" size="sm" onClick={() => setMode("chat")}>Thử AI lại</Button>}>
            AI đang tạm không khả dụng. Trả lời 4 câu hỏi ngắn để nhận đề xuất build – yêu cầu bạn đã nhập được giữ lại.
          </Alert>
        )}
        <div className={styles.formHead}>{modeSwitch}</div>
        <GuidedForm
          initial={constraints}
          onCancel={() => setMode("chat")}
          onSubmit={(c) => {
            const next = { ...constraints, ...c };
            setConstraints(next);
            setMode("chat");
            push({ role: "user", text: `(Form) ${describe(next)}` });
            generate(next);
          }}
        />
      </div>
    );

  return (
    <div className={styles.page}>
      <div className={styles.head}>
        <div>
          <h1 className="h1">Build with AI</h1>
          <p className="body-sm text-secondary">Bạn muốn build PC như thế nào? – Mô tả nhu cầu, AI chỉ đề xuất từ hàng đang có và mọi build đều qua kiểm tra tương thích.</p>
        </div>
        {modeSwitch}
      </div>

      <div className={styles.layout}>
        <section className={styles.chat}>
          <div className={styles.thread}>
            {messages.length === 0 && (
              <div className={styles.start}>
                <span className={styles.startIcon}>
                  <Icon name="sparkle" size={28} />
                </span>
                <h2 className="h3">Mô tả chiếc PC bạn muốn</h2>
                <p className="body-sm text-secondary">Càng cụ thể càng tốt: ngân sách, mục đích, game/phần mềm hay dùng, hãng ưa thích…</p>
                <div className={styles.chipRow}>
                  {SUGGESTIONS.map((s) => (
                    <Chip key={s} onClick={() => send(s)}>
                      {s}
                    </Chip>
                  ))}
                </div>
              </div>
            )}

            {messages.map((m) =>
              m.role === "user" ? (
                <div key={m.id} className={styles.msgRow}>
                  <span className={styles.avatar}>
                    <Icon name="user" size={14} />
                  </span>
                  <div className={styles.bubbleUser}>{m.text}</div>
                </div>
              ) : (
                <div key={m.id} className={styles.msgRow}>
                  <span className={`${styles.avatar} ${styles.avatarAi}`}>
                    <Icon name="sparkle" size={14} />
                  </span>
                  <div className={styles.bubbleAi}>
                    <p>{m.text}</p>
                    {m.type === "confirm" && status === "confirm" && (
                      <div className={styles.bubbleActions}>
                        <Button onClick={() => generate()}>Xác nhận & tạo build</Button>
                        <Button variant="secondary" onClick={() => document.getElementById("ai-input")?.focus()}>
                          Sửa yêu cầu
                        </Button>
                      </div>
                    )}
                    {m.chips && (
                      <div className={styles.chipRow}>
                        {m.chips.map((c) => (
                          <Chip key={c} onClick={() => send(c)}>
                            {c}
                          </Chip>
                        ))}
                      </div>
                    )}
                  </div>
                </div>
              )
            )}

            {status === "extracting" && (
              <div className={styles.msgRow}>
                <span className={`${styles.avatar} ${styles.avatarAi}`}>
                  <Icon name="sparkle" size={14} />
                </span>
                <div className={styles.bubbleAi}>
                  <p className={styles.genTitle}>
                    <Spinner size={16} /> Đang đọc yêu cầu…
                  </p>
                </div>
              </div>
            )}

            {status === "generating" && (
              <div className={styles.msgRow}>
                <span className={`${styles.avatar} ${styles.avatarAi}`}>
                  <Icon name="sparkle" size={14} />
                </span>
                <div className={styles.bubbleAi}>
                  <p className={styles.genTitle}>
                    <Spinner size={16} /> Đang tạo build…
                  </p>
                  <ul className={styles.stages}>
                    {STAGES.map((s, i) => (
                      <li key={s} className={i < stage ? styles.stageDone : i === stage ? styles.stageNow : ""}>
                        <Icon name={i < stage ? "check" : "circle"} size={14} /> {s}
                      </li>
                    ))}
                  </ul>
                  <div className={styles.skeleton} />
                  <div className={styles.skeleton} style={{ width: "70%" }} />
                </div>
              </div>
            )}

            {status === "done" && result?.items && (
              <div className={styles.msgRow}>
                <span className={`${styles.avatar} ${styles.avatarAi}`}>
                  <Icon name="sparkle" size={14} />
                </span>
                <div className={styles.bubbleAi}>
                  <p className="caption text-tertiary">
                    <Icon name="check" size={12} style={{ display: "inline" }} /> Đã trích xuất yêu cầu → chọn sản phẩm → kiểm tra tương thích ({result.seconds}s)
                  </p>
                  <div className={styles.result}>
                    <div className={styles.resultHead}>
                      <strong>{result.name}</strong>
                      {result.valid ? <Badge status="success">Tương thích · còn hàng · vừa ngân sách</Badge> : <Badge status="warning">Cần xem lại</Badge>}
                      <strong className={styles.resultTotal}>{formatVnd(result.total)}</strong>
                    </div>

                    {result.unmet?.length > 0 && (
                      <Alert tone="warning">
                        {result.unmet.map((u) => (
                          <div key={u}>{u}</div>
                        ))}
                      </Alert>
                    )}

                    {result.items.length > 0 && (
                      <table className={styles.resultTable}>
                        <tbody>
                          {result.items.map((i) => (
                            <tr key={i.productId}>
                              <th>{CATEGORY_META[i.category]?.short}</th>
                              <td>{i.name}</td>
                              <td className={styles.right}>{formatVnd(i.price)}</td>
                            </tr>
                          ))}
                        </tbody>
                      </table>
                    )}

                    {result.issues?.length > 0 && (
                      <ul className="body-sm text-secondary">
                        {result.issues.map((i) => (
                          <li key={i.rule}>
                            <Icon name="alert" size={12} style={{ display: "inline" }} /> {i.message}
                          </li>
                        ))}
                      </ul>
                    )}

                    {result.items.length > 0 && (
                      <div className={styles.why}>
                        <strong>Vì sao chọn vậy?</strong>
                        <p className="body-sm text-secondary">{result.summary}</p>
                        <ul>
                          {result.items.map((i) => (
                            <li key={i.productId}>
                              {CATEGORY_META[i.category]?.short}: {i.reason}
                            </li>
                          ))}
                        </ul>
                        {result.tradeOffs?.length > 0 && (
                          <>
                            <strong>Đánh đổi</strong>
                            <ul>
                              {result.tradeOffs.map((t) => (
                                <li key={t}>{t}</li>
                              ))}
                            </ul>
                          </>
                        )}
                      </div>
                    )}

                    <div className={styles.bubbleActions}>
                      {result.items.length > 0 ? (
                        <>
                          <Button onClick={() => apply("review")} loading={applying}>
                            {isAuthenticated ? "Xem Build Review" : "Mở trong Builder"}
                          </Button>
                          {isAuthenticated && (
                            <Button variant="secondary" onClick={() => apply("builder")} disabled={applying}>
                              Chỉnh trong Manual Builder
                            </Button>
                          )}
                        </>
                      ) : (
                        <Button variant="secondary" to="/builder">
                          Tự build thủ công
                        </Button>
                      )}
                      <Button variant="ghost" onClick={() => generate()}>
                        Tạo lại
                      </Button>
                    </div>
                  </div>
                </div>
              </div>
            )}

            {status === "error" && (
              <div className={styles.msgRow}>
                <span className={`${styles.avatar} ${styles.avatarError}`}>
                  <Icon name="alert" size={14} />
                </span>
                <div className={`${styles.bubbleAi} ${styles.bubbleError}`}>
                  <p>
                    <strong>Không tạo được build.</strong> {result?.error}
                  </p>
                  <p className="caption text-tertiary">Yêu cầu bạn đã nhập vẫn được giữ nguyên.</p>
                  <div className={styles.bubbleActions}>
                    <Button icon="refresh" onClick={() => generate()}>
                      Thử lại
                    </Button>
                    <Button variant="secondary" onClick={() => setMode("form")}>
                      Dùng form từng bước
                    </Button>
                    <Button variant="ghost" to="/builder">
                      Tự build thủ công
                    </Button>
                  </div>
                </div>
              </div>
            )}
            <div ref={endRef} />
          </div>

          <p className="caption text-tertiary">Thiếu thông tin quan trọng (ngân sách, mục đích) → AI hỏi lại trước khi tạo build.</p>
          <form
            className={styles.inputBar}
            onSubmit={(e) => {
              e.preventDefault();
              send(input);
            }}
          >
            <Icon name="sparkle" size={18} />
            <input id="ai-input" value={input} onChange={(e) => setInput(e.target.value)} placeholder='Nhập thêm yêu cầu, VD: "rẻ hơn 3 triệu" hoặc "đổi sang card NVIDIA"' disabled={busy} />
            <button type="submit" disabled={!input.trim() || busy} aria-label="Gửi">
              <Icon name="send" size={18} />
            </button>
          </form>
        </section>

        <aside className={styles.panel}>
          <div className={styles.panelHead}>
            <h2 className="h3">Yêu cầu đã hiểu</h2>
            {status === "confirm" ? <Badge status="warning">Chờ xác nhận</Badge> : status === "done" || status === "generating" ? <Badge status="success">Đã xác nhận</Badge> : null}
          </div>
          <div className={styles.rows}>
            {constraintRows(constraints).map((r) => (
              <div key={r.key} className={styles.constraint}>
                <span>{r.label}</span>
                <strong>{r.value}</strong>
                <button onClick={() => setMode("form")} aria-label={`Sửa ${r.label}`}>
                  <Icon name="pen" size={14} />
                </button>
              </div>
            ))}
          </div>
          <Button block onClick={() => generate()} disabled={!!missingInfo(constraints).length || busy}>
            Tạo lại build với yêu cầu này
          </Button>
          <p className={styles.note}>
            <Icon name="info" size={14} /> AI chỉ tư vấn. Giá & tồn kho được kiểm tra lại khi thêm vào giỏ. AI không tự đặt hàng.
          </p>
          <strong className="body-sm">Gợi ý khác</strong>
          <div className={styles.chipRow}>
            {SUGGESTIONS.slice(1).map((s) => (
              <Chip
                key={s}
                onClick={() => {
                  reset();
                  setTimeout(() => send(s, EMPTY_CONSTRAINTS), 0);
                }}
              >
                {s}
              </Chip>
            ))}
          </div>
        </aside>
      </div>
    </div>
  );
}
