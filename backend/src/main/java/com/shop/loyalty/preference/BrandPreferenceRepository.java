package com.shop.loyalty.preference;

import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface BrandPreferenceRepository extends JpaRepository<CustomerBrandPreference, Long> {

    @EntityGraph(attributePaths = "brand")
    List<CustomerBrandPreference> findByCustomerIdOrderByTotalSpentDesc(Long customerId);

    @Modifying
    @Query("delete from CustomerBrandPreference p where p.customer.id = :customerId")
    void deleteByCustomerId(@Param("customerId") Long customerId);

    /** Customers who bought the brand at least {@code min} times. */
    @Query("""
            select p.customer.id from CustomerBrandPreference p
            where p.brand.id = :brandId and p.purchaseCount >= :min
            """)
    List<Long> customersBuyingBrand(@Param("brandId") Long brandId, @Param("min") int min);
}
