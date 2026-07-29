package com.example.demo.repository;


import com.example.demo.model.Status;
import com.example.demo.model.OrderTracking;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

@Repository
public interface OrderTrackingRepo extends JpaRepository<OrderTracking, Long> {
    @Query("""
    SELECT w 
    FROM OrderTracking w 
    JOIN FETCH w.invoice p
    WHERE w.status = :status
""")
    List<OrderTracking> findByStatus(@Param("status") Status status);

    @Query("""
    SELECT w
    FROM OrderTracking w
    JOIN FETCH w.invoice p
    WHERE p.tenant.id = :tenantId
    AND w.status = :status
""")
    List<OrderTracking> findByTenantIdAndStatus(@Param("tenantId") Long tenantId, @Param("status") Status status);

    Optional<OrderTracking> findByInvoice_Id(Long invoiceId);

    Optional<OrderTracking> findByIdAndInvoice_Tenant_Id(Long id, Long tenantId);


    @Query("""
    SELECT COUNT(w)
    FROM OrderTracking w
    JOIN w.invoice p
    WHERE p.fechaEntrega BETWEEN :today AND :endOfWeek
""")
    long countFechaEntrega(@Param("today") LocalDate today, @Param("endOfWeek") LocalDate endOfWeek);

    @Query("""
    SELECT COUNT(w)
    FROM OrderTracking w
    JOIN w.invoice p
    WHERE p.tenant.id = :tenantId
    AND p.fechaEntrega BETWEEN :today AND :endOfWeek
""")
    long countFechaEntregaByTenant(@Param("tenantId") Long tenantId,
                                   @Param("today") LocalDate today,
                                   @Param("endOfWeek") LocalDate endOfWeek);

    @Query("""
    SELECT w.status, COUNT(w)
    FROM OrderTracking w
    JOIN w.invoice p
    WHERE p.tenant.id = :tenantId
    GROUP BY w.status
""")
    List<Object[]> countOrdersByStatusForTenant(@Param("tenantId") Long tenantId);


}
