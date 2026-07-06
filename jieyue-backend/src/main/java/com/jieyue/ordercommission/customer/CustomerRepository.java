package com.jieyue.ordercommission.customer;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface CustomerRepository extends JpaRepository<Customer, Long> {

    Optional<Customer> findByCustomerCode(String customerCode);

    boolean existsByCustomerCode(String customerCode);

    boolean existsByCustomerCodeAndIdNot(String customerCode, Long id);

    List<Customer> findByStatus(CustomerStatus status);

    @Query("""
            SELECT c FROM Customer c
            WHERE (:name IS NULL OR :name = '' OR LOWER(c.customerName) LIKE LOWER(CONCAT('%', :name, '%')))
              AND (:code IS NULL OR :code = '' OR LOWER(c.customerCode) LIKE LOWER(CONCAT('%', :code, '%')))
            ORDER BY c.id DESC
            """)
    Page<Customer> search(@Param("name") String name, @Param("code") String code, Pageable pageable);
}
