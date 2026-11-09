import Badge from "../../../components/ui/Badge/Badge";
import { ORDER_STATUS } from "../../../utils/constants";

export default function OrderStatusBadge({ status }) {
  const s = ORDER_STATUS[status] || { label: status, tone: "neutral" };
  return <Badge status={s.tone}>{s.label}</Badge>;
}
