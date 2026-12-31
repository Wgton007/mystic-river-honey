package com.mysticriverhoney.service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.mysticriverhoney.entity.Expenses;
import com.mysticriverhoney.entity.JarType;
import com.mysticriverhoney.entity.SaleItem;
import com.mysticriverhoney.entity.Sales;
import com.mysticriverhoney.repository.JarTypeRepository;
import com.mysticriverhoney.service.ProductionService.HoneySummary;

/*
 * =====================================================
 * MYSTIC RIVER HONEY
 * REPORTS SERVICE
 * =====================================================
 *
 * Responsavel pelos calculos dos relatorios.
 *
 * REGRAS:
 *
 * - Apenas consulta dados.
 * - Nao movimenta estoque.
 * - Labor nao representa despesa financeira.
 * - Sem registros financeiros, retorna null.
 * - null significa informacao indisponivel.
 * - Zero somente quando puder ser calculado.
 * - Registros CSV sem temporada confirmada
 *   nao entram nos totais financeiros.
 */
@Service
public class ReportsService {

    private final SalesService salesService;
    private final ExpensesService expensesService;
    private final LaborService laborService;
    private final ProductionService productionService;
    private final JarTypeRepository jarTypeRepository;

    public ReportsService(
            SalesService salesService,
            ExpensesService expensesService,
            LaborService laborService,
            ProductionService productionService,
            JarTypeRepository jarTypeRepository) {

        this.salesService = salesService;
        this.expensesService = expensesService;
        this.laborService = laborService;
        this.productionService = productionService;
        this.jarTypeRepository = jarTypeRepository;
    }

    /*
     * =====================================================
     * TOTAL REVENUE
     * =====================================================
     *
     * Sem vendas cadastradas, nao podemos afirmar
     * que a receita historica foi zero.
     *
     * Por isso retornamos null.
     */
    @Transactional(readOnly = true)
    public BigDecimal calcularTotalVendas(Long seasonId) {

        List<Sales> vendas =
                salesService.listarPorTemporada(seasonId);

        if (vendas.isEmpty()) {
            return null;
        }

        BigDecimal total = BigDecimal.ZERO;
        boolean encontrouValor = false;

        for (Sales venda : vendas) {

            if (venda.getTotalSale() != null) {

                total = total.add(venda.getTotalSale());
                encontrouValor = true;
            }
        }

        return encontrouValor ? total : null;
    }

    /*
     * =====================================================
     * TOTAL EXPENSES
     * =====================================================
     *
     * Sem despesas registradas, retorna null.
     *
     * Isso nao significa que nenhuma despesa
     * ocorreu naquela temporada.
     */
    @Transactional(readOnly = true)
    public BigDecimal calcularTotalDespesas(Long seasonId) {

        List<Expenses> despesas =
                expensesService.listarPorTemporada(seasonId);

        boolean encontrouValor = false;

        for (Expenses despesa : despesas) {

            if (!"Labor".equalsIgnoreCase(
                    despesa.getCategory())
                    && despesa.getTotalCost() != null) {

                encontrouValor = true;
                break;
            }
        }

        if (!encontrouValor) {
            return null;
        }

        return expensesService.calcularTotalPorTemporada(
                seasonId
        );
    }

    /*
     * =====================================================
     * NET PROFIT
     * =====================================================
     *
     * Lucro = Receita - Despesas.
     *
     * Se algum componente estiver desconhecido,
     * nao apresentamos um resultado inventado.
     */
    @Transactional(readOnly = true)
    public BigDecimal calcularLucro(Long seasonId) {

        BigDecimal receita = calcularTotalVendas(seasonId);
        BigDecimal despesas = calcularTotalDespesas(seasonId);

        if (receita == null || despesas == null) {
            return null;
        }

        return receita.subtract(despesas);
    }

    /*
     * =====================================================
     * LABOR HOURS
     * =====================================================
     */
    @Transactional(readOnly = true)
    public BigDecimal calcularTotalHoras(Long seasonId) {

        return laborService.calcularTotalHoras(seasonId);
    }

    /*
     * =====================================================
     * PROFIT PER HOUR
     * =====================================================
     *
     * So calcula quando conhecemos o lucro
     * e existem horas registradas.
     */
    @Transactional(readOnly = true)
    public BigDecimal calcularLucroPorHora(Long seasonId) {

        BigDecimal horas = calcularTotalHoras(seasonId);
        BigDecimal lucro = calcularLucro(seasonId);

        if (horas == null
                || horas.compareTo(BigDecimal.ZERO) <= 0
                || lucro == null) {

            return null;
        }

        return lucro.divide(
                horas,
                2,
                RoundingMode.HALF_UP
        );
    }

    /*
     * =====================================================
     * PROFIT MARGIN
     * =====================================================
     */
    @Transactional(readOnly = true)
    public BigDecimal calcularMargemLucro(Long seasonId) {

        BigDecimal receita = calcularTotalVendas(seasonId);
        BigDecimal lucro = calcularLucro(seasonId);

        if (receita == null
                || receita.compareTo(BigDecimal.ZERO) <= 0
                || lucro == null) {

            return null;
        }

        return lucro
                .divide(receita, 4, RoundingMode.HALF_UP)
                .multiply(BigDecimal.valueOf(100))
                .setScale(2, RoundingMode.HALF_UP);
    }

    /*
     * =====================================================
     * PRODUCTION SUMMARY
     * =====================================================
     *
     * Preserva os calculos existentes.
     *
     * Os valores historicos de Production
     * nao alteram automaticamente Products.
     */
    @Transactional(readOnly = true)
    public HoneySummary calcularResumoProducao(Long seasonId) {

        return productionService.calcularResumoPorTemporada(
                seasonId
        );
    }

    /*
     * =====================================================
     * SALES SUMMARY
     * =====================================================
     *
     * Consulta somente Sales operacionais.
     *
     * Nao mistura vendas incompletas do CSV.
     */
    @Transactional(readOnly = true)
    public SalesSummary calcularResumoVendas(Long seasonId) {

        SalesSummary summary = new SalesSummary();

        List<Sales> vendas =
                salesService.listarPorTemporada(seasonId);

        if (vendas.isEmpty()) {
            return summary;
        }

        for (Sales venda : vendas) {

            summary.totalSales++;

            for (SaleItem item :
                    salesService.listarItensDaVenda(
                            venda.getId())) {

                summary.totalJarsSold += item.getQuantity();

                JarType jarType = jarTypeRepository
                        .findById(item.getJarTypeId())
                        .orElseThrow(() ->
                                new IllegalArgumentException(
                                        "Jar Type not found."
                                )
                        );

                BigDecimal honeySold =
                        BigDecimal.valueOf(jarType.getSizeOz())
                                .multiply(
                                        BigDecimal.valueOf(
                                                item.getQuantity()
                                        )
                                )
                                .divide(
                                        BigDecimal.valueOf(16),
                                        2,
                                        RoundingMode.HALF_UP
                                );

                if (item.getProductId().equals(1L)) {

                    summary.lightHoneySold =
                            summary.lightHoneySold.add(honeySold);

                } else if (item.getProductId().equals(2L)) {

                    summary.darkHoneySold =
                            summary.darkHoneySold.add(honeySold);
                }
            }
        }

        summary.totalRevenue = calcularTotalVendas(seasonId);

        return summary;
    }

    /*
     * =====================================================
     * SALES SUMMARY DTO
     * =====================================================
     *
     * Guarda os resultados calculados.
     *
     * hasSales informa se existem vendas
     * cadastradas na temporada.
     */
    public static class SalesSummary {

        private int totalSales = 0;
        private int totalJarsSold = 0;

        private BigDecimal lightHoneySold = BigDecimal.ZERO;
        private BigDecimal darkHoneySold = BigDecimal.ZERO;

        private BigDecimal totalRevenue = null;

        public int getTotalSales() {
            return totalSales;
        }

        public int getTotalJarsSold() {
            return totalJarsSold;
        }

        public BigDecimal getLightHoneySold() {
            return lightHoneySold;
        }

        public BigDecimal getDarkHoneySold() {
            return darkHoneySold;
        }

        public BigDecimal getTotalHoneySold() {
            return lightHoneySold.add(darkHoneySold);
        }

        public BigDecimal getTotalRevenue() {
            return totalRevenue;
        }

        public boolean isHasSales() {
            return totalSales > 0;
        }
    }

    /*
     * =====================================================
     * EXPENSES BY CATEGORY
     * =====================================================
     *
     * Agrupa somente despesas financeiras.
     *
     * Nenhuma informacao e alterada.
     */
    @Transactional(readOnly = true)
    public Map<String, BigDecimal> calcularDespesasPorCategoria(
            Long seasonId) {

        Map<String, BigDecimal> totals =
                new LinkedHashMap<>();

        for (Expenses expense :
                expensesService.listarPorTemporada(seasonId)) {

            if (expense.getCategory() == null
                    || "Labor".equalsIgnoreCase(
                            expense.getCategory())) {
                continue;
            }

            if (expense.getTotalCost() == null) {
                continue;
            }

            totals.merge(
                    expense.getCategory(),
                    expense.getTotalCost(),
                    BigDecimal::add
            );
        }

        return totals;
    }
}