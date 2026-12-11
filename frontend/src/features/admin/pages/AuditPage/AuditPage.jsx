import { Card, EmptyState } from "../../../../components/ui/misc/misc";
import { PageLoader } from "../../../../components/ui/Spinner/Spinner";
import { AdminPageHeader } from "../../../../components/layout/AdminLayout/AdminLayout";
import { formatDateTime } from "../../../../utils/format";
import { useAudit } from "../../hooks/useAdmin";
import styles from "../../components/admin.module.css";

/** Audit log (Owner) — GET /admin/audit, mới nhất trước. */
export default function AuditPage() {
  const { data, isLoading, error } = useAudit({ page: 0, size: 100 });
  if (isLoading) return <PageLoader />;
  const rows = data?.items || [];
  return (
    <>
      <AdminPageHeader title="Audit log" description="Thay đổi sản phẩm, danh mục, tồn kho, trạng thái đơn, nhân viên, flash sale và CRM." />
      {error || !rows.length ? (
        <Card>
          <EmptyState icon="shield" title={error ? "Chưa kết nối được audit log" : "Chưa có bản ghi"} description={error?.message || "Thao tác của nhân viên sẽ xuất hiện tại đây."} />
        </Card>
      ) : (
        <div className={styles.tableWrap}>
          <table className={styles.table}>
            <thead>
              <tr>
                <th>Thời gian</th>
                <th>Người thực hiện</th>
                <th>Hành động</th>
                <th>Đối tượng</th>
                <th>Chi tiết</th>
              </tr>
            </thead>
            <tbody>
              {rows.map((r) => (
                <tr key={r.id}>
                  <td>{formatDateTime(r.at)}</td>
                  <td>{r.actor}</td>
                  <td className={styles.mono}>{r.action}</td>
                  <td className={styles.mono} title={r.target}>{r.resourceType || r.target}</td>
                  <td>{r.detail}</td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>
      )}
    </>
  );
}
