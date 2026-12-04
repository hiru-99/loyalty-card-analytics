package com.shop.loyalty.customer;

import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;

public interface CustomerRepository extends JpaRepository<Customer, Long> {

    @EntityGraph(attributePaths = "card")
    List<Customer> findAllByOrderByFirstNameAscLastNameAsc();

    @Query("select c.id from Customer c order by c.id")
    List<Long> findAllIds();

    boolean existsByEmailIgnoreCase(String email);
}
