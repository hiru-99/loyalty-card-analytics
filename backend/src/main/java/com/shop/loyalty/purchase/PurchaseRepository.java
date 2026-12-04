package com.shop.loyalty.purchase;

import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

public interface PurchaseRepository extends JpaRepository<Purchase, Long> {

    List<Purchase> findByCardCustomerIdOrderByPurchasedAtDesc(Long customerId, Pageable pageable);

    List<Purchase> findByCardCustomerIdAndPurchasedAtGreaterThanEqualOrderByPurchasedAtAsc(
            Long customerId, LocalDateTime since);

    // ---- per-customer buying profile -------------------------------------------------------

    @Query("""
            select new com.shop.loyalty.purchase.ProductAggregate(
                pr.id, count(distinct pu.id), sum(pi.quantity), min(pu.purchasedAt), max(pu.purchasedAt))
            from PurchaseItem pi join pi.purchase pu join pi.product pr
            where pu.card.customer.id = :customerId and pu.purchasedAt >= :since
            group by pr.id
            """)
    List<ProductAggregate> productAggregates(@Param("customerId") Long customerId,
                                             @Param("since") LocalDateTime since);

    @Query("""
            select new com.shop.loyalty.purchase.BrandAggregate(
                b.id, count(distinct pu.id), sum(pi.quantity), sum(pi.lineTotal), max(pu.purchasedAt))
            from PurchaseItem pi join pi.purchase pu join pi.product pr join pr.brand b
            where pu.card.customer.id = :customerId and pu.purchasedAt >= :since
            group by b.id
            """)
    List<BrandAggregate> brandAggregates(@Param("customerId") Long customerId,
                                         @Param("since") LocalDateTime since);

    // ---- store-wide stats (admin) ----------------------------------------------------------

    @Query("""
            select new com.shop.loyalty.purchase.SalesRow(
                b.id, b.name, sum(pi.quantity), sum(pi.lineTotal), count(distinct pu.card.id))
            from PurchaseItem pi join pi.purchase pu join pi.product pr join pr.brand b
            where pu.purchasedAt >= :since
            group by b.id, b.name
            order by sum(pi.lineTotal) desc
            """)
    List<SalesRow> brandSales(@Param("since") LocalDateTime since);

    @Query("""
            select new com.shop.loyalty.purchase.SalesRow(
                pr.id, pr.name, sum(pi.quantity), sum(pi.lineTotal), count(distinct pu.card.id))
            from PurchaseItem pi join pi.purchase pu join pi.product pr
            where pu.purchasedAt >= :since
            group by pr.id, pr.name
            order by sum(pi.quantity) desc
            """)
    List<SalesRow> productSales(@Param("since") LocalDateTime since);

    @Query("""
            select new com.shop.loyalty.purchase.SalesRow(
                c.id, c.name, sum(pi.quantity), sum(pi.lineTotal), count(distinct pu.card.id))
            from PurchaseItem pi join pi.purchase pu join pi.product pr join pr.category c
            where pu.purchasedAt >= :since
            group by c.id, c.name
            order by sum(pi.lineTotal) desc
            """)
    List<SalesRow> categorySales(@Param("since") LocalDateTime since);

    long countByPurchasedAtGreaterThanEqual(LocalDateTime since);

    @Query("select coalesce(sum(p.totalAmount), 0) from Purchase p where p.purchasedAt >= :since")
    BigDecimal revenueSince(@Param("since") LocalDateTime since);
}
