package com.mysticriverhoney.service;

import java.math.BigDecimal;
import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.mysticriverhoney.entity.Product;
import com.mysticriverhoney.service.ReportsService.SalesSummary;

/*
 * =====================================================
 * MYSTIC RIVER HONEY MANAGEMENT SYSTEM
 * DASHBOARD SERVICE
 * =====================================================
 *
 * Responsavel pelos quatro indicadores
 * apresentados na pagina inicial.
 *
 * INDICADORES:
 *
 * 1. Available Honey
 * 2. Honey Sold
 * 3. Season Revenue
 * 4. Current Profit
 *
 * REGRAS:
 *
 * - Available Honey representa o saldo atual.
 *
 * - Honey Sold utiliza somente vendas
 *   operacionais da temporada.
 *
 * - Revenue utiliza os totais das vendas.
 *
 * - Profit utiliza receita menos despesas.
 *
 * - Labor nao representa despesa financeira.
 *
 * - Dados historicos incompletos nao sao
 *   misturados com vendas operacionais.
 *
 * - Nenhum registro e modificado.
 *
 * =====================================================
 */

@Service
public class DashboardService {

    /*
     * =====================================================
     * SERVICES
     * =====================================================
     */

    private final ProductService productService;

    private final ReportsService reportsService;

    /*
     * =====================================================
     * CONSTRUTOR
     * =====================================================
     *
     * O Spring Boot injeta os Services
     * automaticamente.
     */

    public DashboardService(
            ProductService productService,
            ReportsService reportsService) {

        this.productService = productService;
        this.reportsService = reportsService;
    }

    /*
     * =====================================================
     * AVAILABLE HONEY
     * =====================================================
     *
     * Soma o saldo atual de:
     *
     * - Light Honey
     * - Dark Honey
     *
     * Os valores sao consultados diretamente
     * da tabela Product.
     *
     * Nao altera o estoque.
     */

    @Transactional(readOnly = true)
    public BigDecimal calcularMelDisponivel() {

        List<Product> products =
                productService.getAllProducts();

        BigDecimal total = BigDecimal.ZERO;

        for (Product product : products) {

            /*
             * Ignora produtos sem nome.
             */
            if (product.getName() == null) {
                continue;
            }

            /*
             * Considera somente os dois
             * tipos de mel cadastrados.
             */
            boolean isLightHoney =
                    "Light Honey".equalsIgnoreCase(
                            product.getName()
                    );

            boolean isDarkHoney =
                    "Dark Honey".equalsIgnoreCase(
                            product.getName()
                    );

            if (!isLightHoney && !isDarkHoney) {
                continue;
            }

            /*
             * Ignora quantidades desconhecidas.
             */
            if (product.getAvailableQuantity() == null) {
                continue;
            }

            total = total.add(
                    product.getAvailableQuantity()
            );
        }

        return total;
    }

    /*
     * =====================================================
     * HONEY SOLD
     * =====================================================
     *
     * Utiliza o resumo de vendas
     * calculado pelo ReportsService.
     *
     * O volume e apresentado em libras.
     */

    @Transactional(readOnly = true)
    public BigDecimal calcularMelVendido(Long seasonId) {

        SalesSummary summary =
                reportsService.calcularResumoVendas(
                        seasonId
                );

        /*
         * Sem vendas cadastradas,
         * nao afirmamos que o volume
         * historico foi zero.
         */
        if (summary == null || !summary.isHasSales()) {
            return null;
        }

        return summary.getTotalHoneySold();
    }

    /*
     * =====================================================
     * SEASON REVENUE
     * =====================================================
     *
     * Receita total das vendas operacionais
     * da temporada informada.
     */

    @Transactional(readOnly = true)
    public BigDecimal calcularReceita(Long seasonId) {

        return reportsService.calcularTotalVendas(
                seasonId
        );
    }

    /*
     * =====================================================
     * CURRENT PROFIT
     * =====================================================
     *
     * Lucro = Receita - Despesas financeiras.
     *
     * Labor nao entra no calculo.
     *
     * Preservamos as regras do ReportsService.
     */

    @Transactional(readOnly = true)
    public BigDecimal calcularLucro(Long seasonId) {

        return reportsService.calcularLucro(
                seasonId
        );
    }
}