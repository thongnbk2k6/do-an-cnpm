import Button from "../../components/ui/Button/Button";
import { Card, EmptyState, SectionHeader } from "../../components/ui/misc/misc";
import { PageLoader } from "../../components/ui/Spinner/Spinner";
import { ProductGrid } from "../catalog/components/ProductCard/ProductCard";
import { FlashSaleBanner } from "../flashsale/components/FlashSale";
import { useCurrentFlashSale } from "../flashsale/hooks/useFlashSale";

/** CUS: Deals — sản phẩm của chiến dịch flash sale đang diễn ra (GET /flash-sales/current). */
export default function DealsPage() {
  const { data: sale, isLoading } = useCurrentFlashSale();
  if (isLoading) return <PageLoader />;
  return (
    <div style={{ maxWidth: 1280, margin: "24px auto", padding: "0 16px", width: "100%", display: "grid", gap: 24 }}>
      {sale ? (
        <>
          <FlashSaleBanner sale={sale} />
          <section id="flash-sale">
            <SectionHeader title={`${sale.name} · ${sale.products?.length || 0} sản phẩm`} />
            <ProductGrid products={sale.products || []} />
            <p className="caption text-tertiary" style={{ marginTop: 12 }}>
              Giá sale áp dụng khi còn suất và trong giới hạn mỗi khách; khi hết suất, sản phẩm tính giá thường.
            </p>
          </section>
        </>
      ) : (
        <Card>
          <EmptyState
            icon="bolt"
            title="Hiện chưa có chương trình flash sale"
            description="Chương trình mới sẽ hiển thị tại đây và trên trang chủ khi bắt đầu."
            action={<Button to="/products?sort=price,asc">Xem sản phẩm giá tốt</Button>}
          />
        </Card>
      )}
    </div>
  );
}
