import { useState } from "react";
import Icon from "../../../components/ui/Icon/Icon";
import Badge from "../../../components/ui/Badge/Badge";
import Modal from "../../../components/ui/Modal/Modal";
import Button from "../../../components/ui/Button/Button";
import { Card } from "../../../components/ui/misc/misc";
import { PageLoader } from "../../../components/ui/Spinner/Spinner";
import AccountTabs from "../components/AccountTabs";
import AddressForm, { EMPTY_ADDRESS, formatAddress } from "../components/AddressForm/AddressForm";
import { useAddressActions, useAddresses } from "../hooks/useAccount";
import styles from "./account.module.css";

/** ACC-02 Tab Địa chỉ. */
export default function AddressesPage() {
  const { data: addresses = [], isLoading } = useAddresses();
  const { create, update, remove } = useAddressActions();
  const [editing, setEditing] = useState(null); // address | "new" | null
  const [toDelete, setToDelete] = useState(null);

  if (isLoading) return <PageLoader />;

  const save = (data) => {
    const opts = { onSuccess: () => setEditing(null) };
    if (editing === "new") create.mutate(data, opts);
    else update.mutate({ id: editing.id, data }, opts);
  };

  return (
    <>
      <AccountTabs />
      <div className={styles.addressGrid}>
        {addresses.map((a) => (
          <div key={a.id} className={`${styles.addressCard} ${a.isDefault ? styles.addressDefault : ""}`}>
            <div className={styles.addressHead}>
              <strong>{a.label || "Địa chỉ"}</strong>
              {a.isDefault && <Badge status="success">Mặc định</Badge>}
              <button className={styles.iconBtn} onClick={() => setEditing(a)} aria-label="Sửa địa chỉ">
                <Icon name="pen" size={16} />
              </button>
            </div>
            <p className="body-sm text-secondary">
              {a.recipientName} · {a.phone}
              <br />
              {formatAddress(a)}
            </p>
            <div className={styles.addressActions}>
              {!a.isDefault && (
                <button onClick={() => update.mutate({ id: a.id, data: { isDefault: true } })} className={styles.strong}>
                  Đặt làm mặc định
                </button>
              )}
              <button onClick={() => setToDelete(a)}>Xóa</button>
            </div>
          </div>
        ))}
        <button className={styles.addCard} onClick={() => setEditing("new")}>
          <Icon name="plus" size={20} />
          Thêm địa chỉ
        </button>
      </div>

      {editing && (
        <Card className={styles.formCard}>
          <h2 className="h3">{editing === "new" ? "Thêm địa chỉ mới" : `Sửa địa chỉ “${editing.label || "Địa chỉ"}”`}</h2>
          <AddressForm
            key={editing === "new" ? "new" : editing.id}
            initial={editing === "new" ? { ...EMPTY_ADDRESS, isDefault: addresses.length === 0 } : editing}
            onSubmit={save}
            onCancel={() => setEditing(null)}
            loading={create.isPending || update.isPending}
          />
        </Card>
      )}

      <Modal
        open={!!toDelete}
        onClose={() => setToDelete(null)}
        title="Xóa địa chỉ?"
        icon="trash"
        tone="error"
        footer={
          <>
            <Button variant="secondary" onClick={() => setToDelete(null)}>
              Hủy
            </Button>
            <Button variant="danger" onClick={() => remove.mutate(toDelete.id, { onSuccess: () => setToDelete(null) })} loading={remove.isPending}>
              Xóa
            </Button>
          </>
        }
      >
        {toDelete && formatAddress(toDelete)}
      </Modal>
    </>
  );
}
