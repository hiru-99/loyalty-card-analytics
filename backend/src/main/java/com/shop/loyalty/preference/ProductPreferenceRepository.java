package com.shop.loyalty.preference;

import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface ProductPreferenceRepository extends JpaRepository<CustomerProductPreference, Long> {

    @EntityGraph(attributePaths = {"product", "product.brand", "product.category"})
    List<CustomerProductPreference> findByCustomerIdOrderByScoreDesc(Long customerId);

    @Modifying
    @Query("delete from CustomerProductPreference p where p.customer.id = :customerId")
    void deleteByCustomerId(@Param("customerId") Long customerId);

    /** Customers who bought the product at least {@code min} times. */
    @Query("""
            select p.customer.id from CustomerProductPreference p
            where p.product.id = :productId and p.purchaseCount >= :min
            """)
    List<Long> customersBuyingProduct(@Param("productId") Long productId, @Param("min") int min);

    /** Customers whose purchases of products in the category add up to at least {@code min}. */
    @Query("""
            select p.customer.id from CustomerProductPreference p
            where p.product.category.id = :categoryId
            group by p.customer.id
            having sum(p.purchaseCount) >= :min
            """)
    List<Long> customersBuyingCategory(@Param("categoryId") Long categoryId, @Param("min") long min);
}
