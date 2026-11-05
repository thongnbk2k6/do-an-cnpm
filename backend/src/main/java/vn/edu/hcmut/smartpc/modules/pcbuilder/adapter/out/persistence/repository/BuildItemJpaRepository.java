package vn.edu.hcmut.smartpc.modules.pcbuilder.adapter.out.persistence.repository;

import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import vn.edu.hcmut.smartpc.modules.pcbuilder.adapter.out.persistence.entity.BuildItemId;
import vn.edu.hcmut.smartpc.modules.pcbuilder.adapter.out.persistence.entity.BuildItemJpaEntity;

// Repository truy vấn số lượt lựa chọn linh kiện theo thời gian.
public interface BuildItemJpaRepository extends JpaRepository<BuildItemJpaEntity, BuildItemId> {

    @Query("""
            select i.id.productId as productId, i.category as category, count(distinct i.build.id) as selectionCount
            from BuildItemJpaEntity i
            where i.build.updatedAt >= :from and i.build.updatedAt < :to and i.category is not null
            group by i.id.productId, i.category
            order by count(distinct i.build.id) desc, i.id.productId asc
            """)
    List<TopSelectedRow> findTopSelected(@Param("from") Instant from, @Param("to") Instant to, Pageable pageable);

    interface TopSelectedRow {
        UUID getProductId();
        String getCategory();
        long getSelectionCount();
    }
}
