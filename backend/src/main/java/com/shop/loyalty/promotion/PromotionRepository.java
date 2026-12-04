package com.shop.loyalty.promotion;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDate;
import java.util.List;

public interface PromotionRepository extends JpaRepository<Promotion, Long> {

    List<Promotion> findAllByOrderByStartDateDesc();

    @Query("select p from Promotion p where p.startDate <= :date and p.endDate >= :date order by p.endDate")
    List<Promotion> findActiveOn(@Param("date") LocalDate date);

    @Query("select p.id from Promotion p where p.startDate <= :date and p.endDate >= :date")
    List<Long> findActiveIdsOn(@Param("date") LocalDate date);
}
