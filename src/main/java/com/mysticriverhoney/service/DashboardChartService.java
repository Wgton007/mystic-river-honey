package com.mysticriverhoney.service;

import java.math.BigDecimal;
import java.math.RoundingMode;

import java.time.LocalDateTime;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.mysticriverhoney.entity.Expenses;
import com.mysticriverhoney.entity.JarType;
import com.mysticriverhoney.entity.SaleItem;
import com.mysticriverhoney.entity.Sales;
import com.mysticriverhoney.entity.Season;

import com.mysticriverhoney.repository.ExpensesRepository;
import com.mysticriverhoney.repository.JarTypeRepository;
import com.mysticriverhoney.repository.SaleItemRepository;
import com.mysticriverhoney.repository.SalesRepository;
import com.mysticriverhoney.repository.SeasonRepository;

/*
 * =====================================================
 * MYSTIC RIVER HONEY MANAGEMENT SYSTEM
 * DASHBOARD CHART SERVICE
 * =====================================================
 *
 * Responsavel pelos minigraficos do dashboard.
 *
 * INDICADORES:
 *
 * 1. Honey Sold:
 *    Quantidade de mel vendida por mes.
 *
 * 2. Season Revenue:
 *    Receita de vendas por mes.
 *
 * 3. Current Profit:
 *    Lucro acumulado durante a temporada.
 *
 * REGRAS:
 *
 * - Utiliza somente a temporada informada.
 * - Agrupa os registros por mes.
 * - Consulta dados reais do banco.
 * - Labor nao representa despesa financeira.
 * - Nao altera vendas, despesas ou estoque.
 * - Nao utiliza dados simulados.
 *
 * IMPORTANTE:
 *
 * Available Honey representa o saldo atual
 * e nao possui grafico historico mensal.
 *
 * =====================================================
 */

@Service
public class DashboardChartService {

    /*
     * =====================================================
     * CONSTANTES
     * =====================================================
     */

    private static final BigDecimal ZERO =
            BigDecimal.ZERO;

    private static final BigDecimal SIXTEEN =
            BigDecimal.valueOf(16);

    /*
     * =====================================================
     * REPOSITORIES
     * =====================================================
     */

    private final SeasonRepository seasonRepository;

    private final SalesRepository salesRepository;

    private final SaleItemRepository saleItemRepository;

    private final JarTypeRepository jarTypeRepository;

    private final ExpensesRepository expensesRepository;

    /*
     * =====================================================
     * CONSTRUTOR
     * =====================================================
     *
     * O Spring Boot injeta os repositories.
     */

    public DashboardChartService(
            SeasonRepository seasonRepository,
            SalesRepository salesRepository,
            SaleItemRepository saleItemRepository,
            JarTypeRepository jarTypeRepository,
            ExpensesRepository expensesRepository) {

        this.seasonRepository = seasonRepository;
        this.salesRepository = salesRepository;
        this.saleItemRepository = saleItemRepository;
        this.jarTypeRepository = jarTypeRepository;
        this.expensesRepository = expensesRepository;
    }

    /*
     * =====================================================
     * CLASSE DOS DADOS MENSAIS
     * =====================================================
     *
     * Cada objeto representa um mes da temporada.
     *
     * Campos:
     *
     * month:
     * Numero do mes, de 1 a 12.
     *
     * honeySold:
     * Volume vendido naquele mes, em lb.
     *
     * revenue:
     * Receita daquele mes.
     *
     * profit:
     * Lucro acumulado ate aquele mes.
     *
     * Os getters permitem que o Thymeleaf
     * envie os valores ao JavaScript.
     */

    public static class MonthlyChartData {

        private final Integer month;

        private final BigDecimal honeySold;

        private final BigDecimal revenue;

        private final BigDecimal profit;

        public MonthlyChartData(
                Integer month,
                BigDecimal honeySold,
                BigDecimal revenue,
                BigDecimal profit) {

            this.month = month;
            this.honeySold = honeySold;
            this.revenue = revenue;
            this.profit = profit;
        }

        public Integer getMonth() {
            return month;
        }

        public BigDecimal getHoneySold() {
            return honeySold;
        }

        public BigDecimal getRevenue() {
            return revenue;
        }

        public BigDecimal getProfit() {
            return profit;
        }
    }

    /*
     * =====================================================
     * CARREGAR DADOS MENSAIS
     * =====================================================
     *
     * Recebe o ID da temporada.
     *
     * Retorna uma lista contendo os 12 meses.
     *
     * Este metodo realiza somente consultas.
     */

    @Transactional(readOnly = true)
    public List<MonthlyChartData> carregarDadosMensais(
            Long seasonId) {

        /*
         * =============================================
         * 1. VALIDAR TEMPORADA
         * =============================================
         */

        if (seasonId == null) {

            throw new IllegalArgumentException(
                    "Season ID is required."
            );
        }

        Season season = seasonRepository
                .findById(seasonId)
                .orElseThrow(() ->
                        new IllegalArgumentException(
                                "Season not found."
                        )
                );

        /*
         * =============================================
         * 2. PREPARAR OS DOZE MESES
         * =============================================
         *
         * Indice 0 = Janeiro
         * Indice 1 = Fevereiro
         * ...
         * Indice 11 = Dezembro
         */

        List<BigDecimal> monthlyHoney =
                new ArrayList<>();

        List<BigDecimal> monthlyRevenue =
                new ArrayList<>();

        List<BigDecimal> monthlyExpenses =
                new ArrayList<>();

        for (int month = 0; month < 12; month++) {

            monthlyHoney.add(ZERO);
            monthlyRevenue.add(ZERO);
            monthlyExpenses.add(ZERO);
        }

        /*
         * =============================================
         * 3. CARREGAR TIPOS DE JARRAS
         * =============================================
         *
         * Precisamos da capacidade de cada jarra
         * para calcular o volume vendido.
         */

        Map<Long, JarType> jarTypes =
                new HashMap<>();

        for (JarType jar : jarTypeRepository.findAll()) {

            jarTypes.put(
                    jar.getId(),
                    jar
            );
        }

        /*
         * =============================================
         * 4. PROCESSAR VENDAS
         * =============================================
         */

        List<Sales> sales =
                salesRepository.findBySeasonId(
                        seasonId
                );

        for (Sales sale : sales) {

            LocalDateTime date = sale.getDate();

            if (date == null) {
                continue;
            }

            /*
             * Utilizamos somente registros cuja
             * data pertence ao ano da temporada.
             *
             * Datas divergentes nao sao corrigidas
             * automaticamente.
             */

            if (date.getYear() != season.getYear()) {
                continue;
            }

            int monthIndex =
                    date.getMonthValue() - 1;

            /*
             * -----------------------------------------
             * RECEITA MENSAL
             * -----------------------------------------
             *
             * Utiliza o total registrado na venda.
             */

            if (sale.getTotalSale() != null) {

                monthlyRevenue.set(
                        monthIndex,
                        monthlyRevenue.get(monthIndex)
                                .add(sale.getTotalSale())
                );
            }

            /*
             * -----------------------------------------
             * VOLUME DE MEL VENDIDO
             * -----------------------------------------
             *
             * Formula:
             *
             * quantidade x capacidade da jarra / 16
             *
             * Resultado em libras.
             */

            List<SaleItem> items =
                    saleItemRepository.findBySaleId(
                            sale.getId()
                    );

            for (SaleItem item : items) {

                JarType jar =
                        jarTypes.get(
                                item.getJarTypeId()
                        );

                /*
                 * Ignora itens sem dados suficientes
                 * para calcular o volume.
                 */

                if (jar == null
                        || jar.getSizeOz() == null
                        || !Double.isFinite(jar.getSizeOz())
                        || jar.getSizeOz() <= 0
                        || item.getQuantity() == null
                        || item.getQuantity() <= 0) {

                    continue;
                }

                BigDecimal pounds =
                        BigDecimal.valueOf(
                                jar.getSizeOz()
                        )
                        .multiply(
                                BigDecimal.valueOf(
                                        item.getQuantity()
                                )
                        )
                        .divide(
                                SIXTEEN,
                                2,
                                RoundingMode.HALF_UP
                        );

                monthlyHoney.set(
                        monthIndex,
                        monthlyHoney.get(monthIndex)
                                .add(pounds)
                );
            }
        }

        /*
         * =============================================
         * 5. PROCESSAR DESPESAS
         * =============================================
         *
         * Labor nao representa despesa financeira.
         */

        List<Expenses> expenses =
                expensesRepository
                        .findBySeasonIdOrderByDateDescIdDesc(
                                seasonId
                        );

        for (Expenses expense : expenses) {

            /*
             * Ignora registros de Labor.
             */

            if ("Labor".equalsIgnoreCase(
                    expense.getCategory())) {

                continue;
            }

            /*
             * Sem data ou valor confirmado,
             * nao podemos atribuir uma despesa
             * a determinado mes.
             */

            if (expense.getDate() == null
                    || expense.getTotalCost() == null) {

                continue;
            }

            LocalDateTime date = expense.getDate();

            /*
             * Nao altera datas divergentes.
             */

            if (date.getYear() != season.getYear()) {
                continue;
            }

            int monthIndex =
                    date.getMonthValue() - 1;

            monthlyExpenses.set(
                    monthIndex,
                    monthlyExpenses.get(monthIndex)
                            .add(expense.getTotalCost())
            );
        }

        /*
         * =============================================
         * 6. MONTAR RESULTADO
         * =============================================
         *
         * Honey Sold:
         * Volume vendido no mes.
         *
         * Revenue:
         * Receita do mes.
         *
         * Profit:
         * Lucro acumulado ate o mes.
         */

        List<MonthlyChartData> results =
                new ArrayList<>();

        BigDecimal accumulatedProfit = ZERO;

        for (int month = 0; month < 12; month++) {

            BigDecimal honey =
                    monthlyHoney.get(month);

            BigDecimal revenue =
                    monthlyRevenue.get(month);

            BigDecimal expensesTotal =
                    monthlyExpenses.get(month);

            /*
             * Lucro mensal.
             */

            BigDecimal monthlyProfit =
                    revenue.subtract(expensesTotal);

            /*
             * Acumula o lucro da temporada.
             */

            accumulatedProfit =
                    accumulatedProfit.add(monthlyProfit);

            /*
             * Adiciona o mes ao resultado.
             */

            results.add(
                    new MonthlyChartData(
                            month + 1,

                            honey.setScale(
                                    2,
                                    RoundingMode.HALF_UP
                            ),

                            revenue.setScale(
                                    2,
                                    RoundingMode.HALF_UP
                            ),

                            accumulatedProfit.setScale(
                                    2,
                                    RoundingMode.HALF_UP
                            )
                    )
            );
        }

        return results;
    }
}