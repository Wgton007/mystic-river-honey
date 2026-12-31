package com.mysticriverhoney.controller;

import java.io.IOException;
import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

import com.mysticriverhoney.entity.Season;

import com.mysticriverhoney.service.HistoricalRecordsService;
import com.mysticriverhoney.service.ReportsService;
import com.mysticriverhoney.service.SeasonReportPdfService;
import com.mysticriverhoney.service.SeasonService;

import jakarta.servlet.http.HttpSession;

import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestParam;

/*
 * =====================================================
 * REPORTS CONTROLLER
 * =====================================================
 *
 * Controla a navegacao e a exibicao dos relatorios.
 *
 * Permite:
 * - Consultar relatorios por temporada.
 * - Consultar registros historicos.
 * - Visualizar os resultados financeiros.
 * - Gerar relatorios em PDF.
 *
 * Os calculos sao realizados pelos Services.
 *
 * Este Controller nao modifica vendas,
 * estoque ou registros do banco de dados.
 */
@Controller
public class ReportsController {

    private final SeasonService seasonService;
    private final ReportsService reportsService;
    private final SeasonReportPdfService seasonReportPdfService;
    private final HistoricalRecordsService historicalRecordsService;

    /*
     * Recebe os Services utilizados pelo Controller.
     */
    public ReportsController(
            SeasonService seasonService,
            ReportsService reportsService,
            SeasonReportPdfService seasonReportPdfService,
            HistoricalRecordsService historicalRecordsService) {

        this.seasonService = seasonService;
        this.reportsService = reportsService;
        this.seasonReportPdfService = seasonReportPdfService;
        this.historicalRecordsService = historicalRecordsService;
    }

    /*
     * Recupera a temporada selecionada na sessao.
     *
     * Se nao houver selecao valida,
     * utiliza a temporada ativa.
     */
    private Season obterTemporadaSelecionada(
            HttpSession session) {

        Season activeSeason =
                seasonService.getActiveSeason();

        if (activeSeason == null) {
            throw new IllegalStateException(
                    "No active season found."
            );
        }

        Long selectedSeasonId =
                (Long) session.getAttribute(
                        "selectedSeasonId"
                );

        if (selectedSeasonId == null) {
            return activeSeason;
        }

        return seasonService
                .getSeasonById(selectedSeasonId)
                .orElse(activeSeason);
    }

    /*
     * Exibe o relatorio da temporada selecionada.
     *
     * A temporada de 2015 utiliza
     * uma pagina historica exclusiva.
     */
    @GetMapping("/reports")
    public String mostrarReports(
            Model model,
            HttpSession session) {

        Season season =
                obterTemporadaSelecionada(session);

        prepararRelatorio(model, season);

        // Pagina especifica para 2015.
        if (Integer.valueOf(2015).equals(
                season.getYear()
        )) {
            return "reports-2015";
        }

        return "reports";
    }

    /*
     * Exibe o relatorio de uma temporada especifica.
     *
     * Permite consultar temporadas antigas
     * sem alterar a temporada selecionada.
     */
    @GetMapping("/reports/season/{id}")
    public String mostrarRelatorioDaTemporada(
            @PathVariable Long id,
            Model model) {

        Season season = seasonService
                .getSeasonById(id)
                .orElseThrow(() ->
                        new IllegalArgumentException(
                                "Season not found: " + id
                        )
                );

        prepararRelatorio(model, season);

        // A temporada de 2015 possui pagina propria.
        if (Integer.valueOf(2015).equals(
                season.getYear()
        )) {
            return "reports-2015";
        }

        return "reports";
    }

    /*
     * Consulta registros de um periodo historico.
     *
     * Os registros sao apresentados separadamente
     * dos calculos financeiros da temporada.
     */
    @GetMapping("/reports/historical")
    public String consultarPeriodoHistorico(
            @RequestParam("period") String periodo,
            Model model,
            HttpSession session) {

        Season season =
                obterTemporadaSelecionada(session);

        prepararRelatorio(model, season);

        List<Map<String, String>> registros =
                historicalRecordsService.listarPorPeriodo(
                        periodo
                );

        model.addAttribute(
                "historicalPeriod",
                periodo
        );

        model.addAttribute(
                "historicalPeriodRecords",
                registros
        );

        return "reports";
    }

    /*
     * Prepara os dados enviados para o HTML.
     *
     * Os valores financeiros sao calculados
     * pelo ReportsService.
     */
    private void prepararRelatorio(
            Model model,
            Season season) {

        Long seasonId = season.getId();

        // Resumo financeiro.
        BigDecimal totalRevenue =
                reportsService.calcularTotalVendas(seasonId);

        BigDecimal totalExpenses =
                reportsService.calcularTotalDespesas(seasonId);

        BigDecimal netProfit =
                reportsService.calcularLucro(seasonId);

        BigDecimal profitMargin =
                reportsService.calcularMargemLucro(seasonId);

        // Resumo das horas de trabalho.
        BigDecimal totalLaborHours =
                reportsService.calcularTotalHoras(seasonId);

        BigDecimal profitPerHour =
                reportsService.calcularLucroPorHora(seasonId);

        // Temporada utilizada no relatorio.
        model.addAttribute(
                "reportSeason",
                season
        );

        // Indicadores financeiros.
        model.addAttribute(
                "totalRevenue",
                totalRevenue
        );

        model.addAttribute(
                "totalExpenses",
                totalExpenses
        );

        model.addAttribute(
                "netProfit",
                netProfit
        );

        model.addAttribute(
                "profitMargin",
                profitMargin
        );

        // Indicadores de trabalho.
        model.addAttribute(
                "totalLaborHours",
                totalLaborHours
        );

        model.addAttribute(
                "profitPerHour",
                profitPerHour
        );

        // Resumo da producao.
        model.addAttribute(
                "productionSummary",
                reportsService.calcularResumoProducao(
                        seasonId
                )
        );

        // Resumo das vendas.
        model.addAttribute(
                "salesSummary",
                reportsService.calcularResumoVendas(
                        seasonId
                )
        );

        // Despesas agrupadas por categoria.
        model.addAttribute(
                "expensesByCategory",
                reportsService.calcularDespesasPorCategoria(
                        seasonId
                )
        );

        /*
         * Registros historicos da temporada.
         *
         * Esses registros sao apresentados
         * separadamente dos totais financeiros.
         */
        model.addAttribute(
                "historicalRecords",
                historicalRecordsService.listarPorTemporada(
                        season.getYear()
                )
        );
    }

    /*
     * Gera o PDF de uma temporada.
     *
     * A criacao do documento fica
     * no SeasonReportPdfService.
     */
    @GetMapping("/reports/season/{id}/pdf")
    public ResponseEntity<byte[]> gerarPdfDaTemporada(
            @PathVariable Long id) throws IOException {

        Season season = seasonService
                .getSeasonById(id)
                .orElseThrow(() ->
                        new IllegalArgumentException(
                                "Season not found: " + id
                        )
                );

        // Gera o documento PDF.
        byte[] pdf =
                seasonReportPdfService.gerarRelatorio(
                        season.getId()
                );

        // Define o nome do arquivo.
        String fileName =
                "MysticRiverHoney_SeasonReport_"
                + season.getYear()
                + ".pdf";

        // Retorna o PDF para visualizacao no navegador.
        return ResponseEntity.ok()
                .header(
                        HttpHeaders.CONTENT_DISPOSITION,
                        "inline; filename=\""
                        + fileName
                        + "\""
                )
                .contentType(MediaType.APPLICATION_PDF)
                .body(pdf);
    }
}