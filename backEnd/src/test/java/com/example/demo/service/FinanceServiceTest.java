package com.example.demo.service;

import com.example.demo.config.TenantContext;
import com.example.demo.dto.FinanceDashboardResponse;
import com.example.demo.model.Costs;
import com.example.demo.model.CostType;
import com.example.demo.model.Inventario;
import com.example.demo.model.Invoice;
import com.example.demo.model.OrderPayments;
import com.example.demo.repository.CostRepo;
import com.example.demo.repository.InvoiceLineItemRepo;
import com.example.demo.repository.InventarioRepo;
import com.example.demo.repository.InvoiceRepo;
import com.example.demo.repository.PaymentRepo;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class FinanceServiceTest {
    private static final Long TENANT_ID = 1L;

    private final InvoiceRepo invoiceRepo = mock(InvoiceRepo.class);
    private final PaymentRepo paymentRepo = mock(PaymentRepo.class);
    private final CostRepo costRepo = mock(CostRepo.class);
    private final InvoiceLineItemRepo invoiceLineItemRepo = mock(InvoiceLineItemRepo.class);
    private final CashPositionService cashPositionService = mock(CashPositionService.class);
    private final InventarioRepo inventarioRepo = mock(InventarioRepo.class);
    private final FinanceService financeService =
            new FinanceService(invoiceRepo, paymentRepo, costRepo, invoiceLineItemRepo, cashPositionService, inventarioRepo);

    @AfterEach
    void clearTenant() {
        TenantContext.clear();
    }

    @Test
    void grossBurnRateMatchesExpensesForThirtyDayRange() {
        LocalDate from = LocalDate.of(2026, 1, 1);
        LocalDate to = LocalDate.of(2026, 1, 30);
        stub(from, to, List.of("1000"), List.of());
        TenantContext.set(TENANT_ID);

        FinanceDashboardResponse response = financeService.dashboard(from, to);

        assertEquals(0, new BigDecimal("1000.00").compareTo(response.grossBurnRate()));
    }

    @Test
    void netBurnRatePositiveWhenExpensesExceedIncome() {
        LocalDate from = LocalDate.of(2026, 1, 1);
        LocalDate to = LocalDate.of(2026, 1, 30);
        stub(from, to, List.of("1000"), List.of("400"));
        TenantContext.set(TENANT_ID);

        FinanceDashboardResponse response = financeService.dashboard(from, to);

        assertEquals(0, new BigDecimal("600.00").compareTo(response.netBurnRate()));
    }

    @Test
    void netBurnRateStaysNegativeAndUnclampedWhenIncomeCoversExpenses() {
        LocalDate from = LocalDate.of(2026, 1, 1);
        LocalDate to = LocalDate.of(2026, 1, 30);
        stub(from, to, List.of("400"), List.of("1000"));
        TenantContext.set(TENANT_ID);

        FinanceDashboardResponse response = financeService.dashboard(from, to);

        assertEquals(0, new BigDecimal("-600.00").compareTo(response.netBurnRate()));
    }

    @Test
    void grossBurnRateNormalizesNonMultipleOfThirtyDayRange() {
        LocalDate from = LocalDate.of(2026, 1, 1);
        LocalDate to = LocalDate.of(2026, 2, 14); // 45 inclusive days
        stub(from, to, List.of("900"), List.of());
        TenantContext.set(TENANT_ID);

        FinanceDashboardResponse response = financeService.dashboard(from, to);

        // monthsInRange = 45/30 = 1.5, so monthly rate = 900 / 1.5 = 600
        assertEquals(0, new BigDecimal("600.00").compareTo(response.grossBurnRate()));
    }

    @Test
    void grossBurnRateExtrapolatesSingleDayRangeToThirtyDays() {
        LocalDate from = LocalDate.of(2026, 1, 1);
        LocalDate to = LocalDate.of(2026, 1, 1);
        stub(from, to, List.of("100"), List.of());
        TenantContext.set(TENANT_ID);

        FinanceDashboardResponse response = financeService.dashboard(from, to);

        assertEquals(0, new BigDecimal("3000.00").compareTo(response.grossBurnRate()));
    }

    @Test
    void burnRatesAreZeroWhenNoCostsOrIncome() {
        LocalDate from = LocalDate.of(2026, 1, 1);
        LocalDate to = LocalDate.of(2026, 1, 30);
        stub(from, to, List.of(), List.of());
        TenantContext.set(TENANT_ID);

        FinanceDashboardResponse response = financeService.dashboard(from, to);

        assertEquals(0, BigDecimal.ZERO.compareTo(response.grossBurnRate()));
        assertEquals(0, BigDecimal.ZERO.compareTo(response.netBurnRate()));
    }

    @Test
    void burnRateOnlyReflectsCurrentTenantsData() {
        LocalDate from = LocalDate.of(2026, 1, 1);
        LocalDate to = LocalDate.of(2026, 1, 30);
        List<Costs> tenantCosts = costsOf(from, List.of("1000"));
        when(costRepo.findByDateBetweenAndTenant_Id(from, to, TENANT_ID)).thenReturn(tenantCosts);
        when(costRepo.findByDateBetweenAndTenant_Id(from, to, 2L)).thenReturn(costsOf(from, List.of("99999")));
        when(invoiceRepo.findByStartDateBetweenAndTenant_Id(from, to, TENANT_ID)).thenReturn(List.of());
        when(invoiceRepo.findByStartDateLessThanEqualAndTenant_Id(to, TENANT_ID)).thenReturn(List.of());
        when(paymentRepo.findByPaymentDateBetweenAndTenant_Id(from, to, TENANT_ID)).thenReturn(List.of());
        when(paymentRepo.findByPaymentDateLessThanEqualAndTenant_Id(to, TENANT_ID)).thenReturn(List.of());
        when(invoiceLineItemRepo.sumCogsByTenantAndDateRange(TENANT_ID, from, to)).thenReturn(BigDecimal.ZERO);
        when(cashPositionService.openingBalanceAsOf(from, TENANT_ID)).thenReturn(BigDecimal.ZERO);
        when(inventarioRepo.findByTenant_IdAndActivoTrue(TENANT_ID)).thenReturn(List.of());
        TenantContext.set(TENANT_ID);

        FinanceDashboardResponse response = financeService.dashboard(from, to);

        assertEquals(0, new BigDecimal("1000.00").compareTo(response.grossBurnRate()));
    }

    @Test
    void inventoryValueSumsCantidadTimesCostoUnitarioAcrossActiveItems() {
        LocalDate from = LocalDate.of(2026, 1, 1);
        LocalDate to = LocalDate.of(2026, 1, 30);
        stub(from, to, List.of(), List.of());

        Inventario item1 = new Inventario();
        item1.setCantidad(new BigDecimal("3"));
        item1.setCostoUnitario(new BigDecimal("100.00"));
        Inventario item2 = new Inventario();
        item2.setCantidad(new BigDecimal("2"));
        item2.setCostoUnitario(new BigDecimal("50.00"));
        when(inventarioRepo.findByTenant_IdAndActivoTrue(TENANT_ID)).thenReturn(List.of(item1, item2));
        TenantContext.set(TENANT_ID);

        FinanceDashboardResponse response = financeService.dashboard(from, to);

        assertEquals(0, new BigDecimal("400.00").compareTo(response.inventoryValue()));
    }

    @Test
    void grossProfitReflectsRealCogsFromSeededSnapshot() {
        LocalDate from = LocalDate.of(2026, 1, 1);
        LocalDate to = LocalDate.of(2026, 1, 30);
        stub(from, to, List.of(), List.of("1000"));
        when(invoiceLineItemRepo.sumCogsByTenantAndDateRange(TENANT_ID, from, to)).thenReturn(new BigDecimal("400.00"));
        TenantContext.set(TENANT_ID);

        FinanceDashboardResponse response = financeService.dashboard(from, to);

        assertEquals(0, new BigDecimal("400.00").compareTo(response.tCogs()));
        assertEquals(0, new BigDecimal("600.00").compareTo(response.grossProfit()));
    }

    private void stub(LocalDate from, LocalDate to, List<String> costAmounts, List<String> incomeAmounts) {
        when(costRepo.findByDateBetweenAndTenant_Id(from, to, TENANT_ID)).thenReturn(costsOf(from, costAmounts));
        when(invoiceRepo.findByStartDateBetweenAndTenant_Id(from, to, TENANT_ID)).thenReturn(invoicesOf(from, incomeAmounts));
        when(invoiceRepo.findByStartDateLessThanEqualAndTenant_Id(to, TENANT_ID)).thenReturn(List.of());
        when(paymentRepo.findByPaymentDateBetweenAndTenant_Id(from, to, TENANT_ID)).thenReturn(List.of());
        when(paymentRepo.findByPaymentDateLessThanEqualAndTenant_Id(to, TENANT_ID)).thenReturn(List.of());
        when(invoiceLineItemRepo.sumCogsByTenantAndDateRange(TENANT_ID, from, to)).thenReturn(BigDecimal.ZERO);
        when(cashPositionService.openingBalanceAsOf(from, TENANT_ID)).thenReturn(BigDecimal.ZERO);
        when(inventarioRepo.findByTenant_IdAndActivoTrue(TENANT_ID)).thenReturn(List.of());
    }

    private List<Costs> costsOf(LocalDate date, List<String> amounts) {
        return amounts.stream().map(amount -> {
            Costs cost = new Costs();
            cost.setAmount(new BigDecimal(amount));
            cost.setDate(date);
            cost.setCostType(CostType.OTHERS);
            return cost;
        }).toList();
    }

    private List<Invoice> invoicesOf(LocalDate date, List<String> amounts) {
        return amounts.stream().map(amount -> {
            Invoice invoice = new Invoice();
            invoice.setPrecio(new BigDecimal(amount));
            invoice.setStartDate(date);
            return invoice;
        }).toList();
    }
}
