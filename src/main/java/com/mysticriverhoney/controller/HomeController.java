package com.mysticriverhoney.controller;

import java.util.List;

import com.mysticriverhoney.entity.Season;

import com.mysticriverhoney.service.SeasonService;
import com.mysticriverhoney.service.DashboardService;
import com.mysticriverhoney.service.DashboardChartService;
import com.mysticriverhoney.service.DashboardChartService.MonthlyChartData;

import jakarta.servlet.http.HttpSession;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

/*
 * =====================================================
 * HOME CONTROLLER
 * =====================================================
 *
 * Responsavel pela pagina inicial.
 *
 * FUNCIONALIDADES:
 *
 * 1. Identificar a temporada ativa.
 * 2. Identificar a temporada selecionada.
 * 3. Apresentar os quatro indicadores reais.
 * 4. Enviar dados mensais para os minigraficos.
 *
 * INDICADORES:
 *
 * - Available Honey
 * - Honey Sold
 * - Season Revenue
 * - Current Profit
 *
 * GRAFICOS:
 *
 * - Honey Sold por mes.
 * - Revenue por mes.
 * - Profit acumulado por mes.
 *
 * REGRAS:
 *
 * - Os indicadores utilizam a temporada ativa.
 * - Os graficos utilizam somente a temporada ativa.
 * - Available Honey representa o estoque atual.
 * - Labor nao representa despesa financeira.
 * - Nenhum dado e modificado no banco.
 *
 * =====================================================
 */

@Controller
public class HomeController {

    /*
     * =====================================================
     * SERVICES
     * =====================================================
     */

    private final SeasonService seasonService;

    private final DashboardService dashboardService;

    private final DashboardChartService dashboardChartService;

    /*
     * =====================================================
     * CONSTRUTOR
     * =====================================================
     *
     * O Spring Boot injeta os Services
     * automaticamente.
     */

    public HomeController(
            SeasonService seasonService,
            DashboardService dashboardService,
            DashboardChartService dashboardChartService) {

        this.seasonService = seasonService;
        this.dashboardService = dashboardService;
        this.dashboardChartService = dashboardChartService;
    }

    /*
     * =====================================================
     * HOME PAGE
     * =====================================================
     *
     * URL:
     *
     * GET /
     *
     * Abre o dashboard principal.
     */

    @GetMapping("/")
    public String home(
            Model model,
            HttpSession session) {

        /*
         * =============================================
         * 1. TEMPORADA ATIVA
         * =============================================
         *
         * Atualmente: 2026.
         */

        Season activeSeason =
                seasonService.getActiveSeason();

        if (activeSeason == null) {

            throw new IllegalStateException(
                    "No active season found."
            );
        }

        /*
         * =============================================
         * 2. TEMPORADA SELECIONADA
         * =============================================
         *
         * A temporada selecionada e armazenada
         * na sessao do usuario.
         *
         * Pode ser 2024, 2025 ou 2026.
         */

        Long selectedSeasonId =
                (Long) session.getAttribute(
                        "selectedSeasonId"
                );

        if (selectedSeasonId == null) {

            selectedSeasonId =
                    activeSeason.getId();

            session.setAttribute(
                    "selectedSeasonId",
                    selectedSeasonId
            );
        }

        Season selectedSeason =
                seasonService
                        .getSeasonById(selectedSeasonId)
                        .orElse(activeSeason);

        /*
         * Mantem a sessao sincronizada.
         */
        session.setAttribute(
                "selectedSeasonId",
                selectedSeason.getId()
        );

        /*
         * =============================================
         * 3. TEMPORADAS
         * =============================================
         */

        model.addAttribute(
                "activeSeason",
                activeSeason
        );

        model.addAttribute(
                "selectedSeason",
                selectedSeason
        );

        /*
         * =============================================
         * 4. INDICADORES REAIS
         * =============================================
         *
         * Todos utilizam a temporada ativa.
         */

        Long activeSeasonId =
                activeSeason.getId();

        /*
         * AVAILABLE HONEY
         *
         * Saldo atual de Light + Dark Honey.
         */
        model.addAttribute(
                "availableHoney",
                dashboardService.calcularMelDisponivel()
        );

        /*
         * HONEY SOLD
         *
         * Volume vendido na temporada ativa.
         */
        model.addAttribute(
                "honeySold",
                dashboardService.calcularMelVendido(
                        activeSeasonId
                )
        );

        /*
         * SEASON REVENUE
         *
         * Receita total das vendas.
         */
        model.addAttribute(
                "seasonRevenue",
                dashboardService.calcularReceita(
                        activeSeasonId
                )
        );

        /*
         * CURRENT PROFIT
         *
         * Receita menos despesas financeiras.
         */
        model.addAttribute(
                "currentProfit",
                dashboardService.calcularLucro(
                        activeSeasonId
                )
        );

        /*
         * =============================================
         * 5. DADOS DOS GRAFICOS MENSAIS
         * =============================================
         *
         * Utilizamos somente a temporada ativa.
         *
         * Exemplo:
         *
         * 2026:
         *
         * Janeiro ate Dezembro.
         *
         * Os dados sao calculados diretamente
         * a partir das vendas e despesas.
         *
         * Nenhuma informacao e modificada.
         */

        List<MonthlyChartData> chartData =
                dashboardChartService
                        .carregarDadosMensais(
                                activeSeasonId
                        );

        model.addAttribute(
                "chartData",
                chartData
        );

        /*
         * =============================================
         * 6. ABRIR DASHBOARD
         * =============================================
         */

        return "home";
    }
}