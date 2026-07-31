package com.example.demo.repository;

import com.example.demo.model.InvoiceLineItem;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.math.BigDecimal;
import java.time.LocalDate;

public interface InvoiceLineItemRepo extends JpaRepository<InvoiceLineItem, Long> {

    @Query(value = """
        SELECT COALESCE(SUM(li.quantity * li.costo_unitario_snapshot), 0)
        FROM invoice_line_items li
        JOIN invoices i ON li.invoice_id = i.id
        WHERE i.tenant_id = :tenantId
          AND i.startdate BETWEEN :from AND :to
        """, nativeQuery = true)
    BigDecimal sumCogsByTenantAndDateRange(@Param("tenantId") Long tenantId,
                                            @Param("from") LocalDate from,
                                            @Param("to") LocalDate to);
}
