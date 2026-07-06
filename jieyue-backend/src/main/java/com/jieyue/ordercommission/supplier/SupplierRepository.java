package com.jieyue.ordercommission.supplier;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface SupplierRepository extends JpaRepository<Supplier, Long> {

    List<Supplier> findByStatus(SupplierStatus status);

    @Query("""
            SELECT s FROM Supplier s
            WHERE (:name IS NULL OR :name = '' OR LOWER(s.supplierName) LIKE LOWER(CONCAT('%', :name, '%')))
              AND (:contact IS NULL OR :contact = '' OR LOWER(s.contactPerson) LIKE LOWER(CONCAT('%', :contact, '%')))
            ORDER BY s.id DESC
            """)
    Page<Supplier> search(@Param("name") String name, @Param("contact") String contact, Pageable pageable);
}
