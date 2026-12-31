package com.mysticriverhoney.controller;

import java.math.BigDecimal;

import com.mysticriverhoney.entity.Season;
import com.mysticriverhoney.service.ProductionService;
import com.mysticriverhoney.service.SeasonService;

import jakarta.servlet.http.HttpSession;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;

/*
 * Controller responsavel pelas producoes de mel.
 *
 * Permite cadastrar producao:
 * - Na temporada ativa.
 * - Nas temporadas historicas 2024 e 2025.
 *
 * O controle do estoque fica no ProductionService.
 */
@Controller
public class ProductionController {

    private final ProductionService productionService;
    private final SeasonService seasonService;

    public ProductionController(
            ProductionService productionService,
            SeasonService seasonService) {

        this.productionService = productionService;
        this.seasonService = seasonService;
    }

    /*
     * Retorna a temporada selecionada.
     * Se nao houver selecao, utiliza a temporada ativa.
     */
    private Season obterTemporada(HttpSession session) {

        Season activeSeason = seasonService.getActiveSeason();

        Long selectedSeasonId =
                (Long) session.getAttribute("selectedSeasonId");

        if (selectedSeasonId == null) {

            session.setAttribute(
                    "selectedSeasonId",
                    activeSeason.getId()
            );

            return activeSeason;
        }

        Season selectedSeason = seasonService
                .getSeasonById(selectedSeasonId)
                .orElse(activeSeason);

        session.setAttribute(
                "selectedSeasonId",
                selectedSeason.getId()
        );

        return selectedSeason;
    }

    /*
     * Verifica se a temporada permite registrar producao.
     *
     * 2024 e 2025: registros historicos.
     * Temporada ativa: funcionamento normal.
     */
    private boolean permiteProducao(
            Season selectedSeason,
            Season activeSeason) {

        if (selectedSeason == null || activeSeason == null) {
            return false;
        }

        boolean temporadaAtiva =
                selectedSeason.getId().equals(activeSeason.getId());

        boolean temporadaHistorica =
                selectedSeason.getYear() == 2024 ||
                selectedSeason.getYear() == 2025;

        return temporadaAtiva || temporadaHistorica;
    }

    /*
     * =====================================================
     * PRODUCTION LIST
     * =====================================================
     *
     * Mostra producoes e resumo da temporada.
     * Este metodo nao modifica registros.
     */
    @GetMapping("/production")
    public String listarProduction(
            Model model,
            HttpSession session) {

        Season selectedSeason = obterTemporada(session);
        Season activeSeason = seasonService.getActiveSeason();

        model.addAttribute(
                "productions",
                productionService.listarPorTemporada(
                        selectedSeason.getId()
                )
        );

        model.addAttribute(
                "honeySummary",
                productionService.calcularResumoPorTemporada(
                        selectedSeason.getId()
                )
        );

        model.addAttribute(
                "selectedSeason",
                selectedSeason
        );

        model.addAttribute(
                "activeSeason",
                activeSeason
        );

        return "production";
    }

    /*
     * =====================================================
     * NEW PRODUCTION
     * =====================================================
     *
     * Abre o formulario para temporadas permitidas.
     */
    @GetMapping("/production/new")
    public String novaProducao(
            Model model,
            HttpSession session) {

        Season selectedSeason = obterTemporada(session);
        Season activeSeason = seasonService.getActiveSeason();

        if (!permiteProducao(selectedSeason, activeSeason)) {
            return "redirect:/production";
        }

        /*
         * Envia a temporada selecionada ao formulario.
         */
        model.addAttribute(
                "selectedSeason",
                selectedSeason
        );

        model.addAttribute(
                "activeSeason",
                activeSeason
        );

        return "production-form";
    }

    /*
     * =====================================================
     * SAVE PRODUCTION
     * =====================================================
     *
     * Confirma a temporada e valida a quantidade.
     */
    @PostMapping("/production/save")
    public String salvarProducao(

            @RequestParam("seasonId")
            Long seasonId,

            @RequestParam("honeyType")
            String honeyType,

            @RequestParam("quantityProduced")
            BigDecimal quantityProduced,

            @RequestParam(
                    value = "notes",
                    required = false
            )
            String notes,

            HttpSession session) {

        Season selectedSeason = obterTemporada(session);
        Season activeSeason = seasonService.getActiveSeason();

        /*
         * Impede registrar producao em uma
         * temporada diferente da selecionada.
         */
        if (!permiteProducao(selectedSeason, activeSeason)
                || seasonId == null
                || !seasonId.equals(selectedSeason.getId())) {

            throw new IllegalArgumentException(
                    "Production is not allowed for this season."
            );
        }

        /*
         * Valida quantidade positiva com
         * no maximo duas casas decimais.
         */
        if (quantityProduced == null ||
                quantityProduced.compareTo(BigDecimal.ZERO) <= 0 ||
                quantityProduced.stripTrailingZeros().scale() > 2) {

            throw new IllegalArgumentException(
                    "Quantity Produced must be greater than zero "
                    + "with at most two decimal places."
            );
        }

        BigDecimal lightHoney = BigDecimal.ZERO;
        BigDecimal darkHoney = BigDecimal.ZERO;

        /*
         * Identifica o tipo de mel.
         */
        if ("LIGHT".equals(honeyType)) {

            lightHoney = quantityProduced;

        } else if ("DARK".equals(honeyType)) {

            darkHoney = quantityProduced;

        } else {

            throw new IllegalArgumentException(
                    "Please select a valid Honey Type."
            );
        }

        /*
         * O Service salva a producao e controla
         * quando o estoque deve ser atualizado.
         */
        productionService.salvarProducao(
                seasonId,
                lightHoney,
                darkHoney,
                notes
        );

        return "redirect:/production";
    }
}