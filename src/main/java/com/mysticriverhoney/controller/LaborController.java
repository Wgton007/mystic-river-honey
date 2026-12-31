package com.mysticriverhoney.controller;

import java.math.BigDecimal;
import java.time.LocalDate;

import com.mysticriverhoney.entity.Labor;
import com.mysticriverhoney.entity.Season;
import com.mysticriverhoney.service.LaborService;
import com.mysticriverhoney.service.SeasonService;

import jakarta.servlet.http.HttpSession;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestParam;

import org.springframework.format.annotation.DateTimeFormat;

import org.springframework.web.servlet.mvc.support.RedirectAttributes;

/*
 * Controller responsavel pelo modulo Labor.
 *
 * Labor registra horas trabalhadas.
 * Nao registra despesas financeiras.
 */
@Controller
public class LaborController {

    private final LaborService laborService;
    private final SeasonService seasonService;

    /*
     * Injecao das dependencias.
     */
    public LaborController(
            LaborService laborService,
            SeasonService seasonService) {

        this.laborService = laborService;
        this.seasonService = seasonService;
    }

    /*
     * =====================================================
     * LABOR LIST
     * =====================================================
     */
    @GetMapping("/labor")
    public String listarLabor(
            Model model,
            HttpSession session) {

        Season activeSeason = seasonService.getActiveSeason();

        if (activeSeason == null) {
            throw new IllegalStateException(
                    "No active season found."
            );
        }

        Long selectedSeasonId =
                (Long) session.getAttribute("selectedSeasonId");

        if (selectedSeasonId == null) {

            selectedSeasonId = activeSeason.getId();

            session.setAttribute(
                    "selectedSeasonId",
                    selectedSeasonId
            );
        }

        Season selectedSeason = seasonService
                .getSeasonById(selectedSeasonId)
                .orElse(activeSeason);

        session.setAttribute(
                "selectedSeasonId",
                selectedSeason.getId()
        );

        model.addAttribute(
                "laborRecords",
                laborService.listarPorTemporada(
                        selectedSeason.getId()
                )
        );

        model.addAttribute(
                "totalHours",
                laborService.calcularTotalHoras(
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

        return "labor";
    }

    /*
     * =====================================================
     * NEW LABOR
     * =====================================================
     */
    @GetMapping("/labor/new")
    public String novoLabor(
            Model model,
            HttpSession session,
            RedirectAttributes redirectAttributes) {

        if (!temporadaAtivaSelecionada(session)) {

            redirectAttributes.addFlashAttribute(
                    "errorMessage",
                    "Labor can only be registered in the active season."
            );

            return "redirect:/labor";
        }

        model.addAttribute(
                "labor",
                new Labor()
        );

        model.addAttribute(
                "editMode",
                false
        );

        return "labor-form";
    }

    /*
     * =====================================================
     * EDIT LABOR
     * =====================================================
     */
    @GetMapping("/labor/edit/{id}")
    public String editarLabor(
            @PathVariable Long id,
            Model model,
            HttpSession session,
            RedirectAttributes redirectAttributes) {

        if (!temporadaAtivaSelecionada(session)) {

            redirectAttributes.addFlashAttribute(
                    "errorMessage",
                    "Historical Labor records are read-only."
            );

            return "redirect:/labor";
        }

        try {

            Labor labor = laborService.buscarPorId(id);

            model.addAttribute("labor", labor);
            model.addAttribute("editMode", true);

            return "labor-form";

        } catch (IllegalArgumentException e) {

            redirectAttributes.addFlashAttribute(
                    "errorMessage",
                    e.getMessage()
            );

            return "redirect:/labor";
        }
    }

    /*
     * =====================================================
     * SAVE NEW LABOR
     * =====================================================
     */
    @PostMapping("/labor/save")
    public String salvarLabor(
            @RequestParam("date")
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
            LocalDate date,

            @RequestParam("activity")
            String activity,

            @RequestParam("hours")
            BigDecimal hours,

            @RequestParam(
                    value = "notes",
                    required = false
            )
            String notes,

            HttpSession session,
            RedirectAttributes redirectAttributes) {

        if (!temporadaAtivaSelecionada(session)) {

            redirectAttributes.addFlashAttribute(
                    "errorMessage",
                    "Labor can only be registered in the active season."
            );

            return "redirect:/labor";
        }

        try {

            laborService.cadastrarLabor(
                    date,
                    activity,
                    hours,
                    notes
            );

            redirectAttributes.addFlashAttribute(
                    "successMessage",
                    "Labor record created successfully."
            );

        } catch (IllegalArgumentException e) {

            redirectAttributes.addFlashAttribute(
                    "errorMessage",
                    e.getMessage()
            );

            return "redirect:/labor/new";
        }

        return "redirect:/labor";
    }

    /*
     * =====================================================
     * UPDATE LABOR
     * =====================================================
     */
    @PostMapping("/labor/update/{id}")
    public String atualizarLabor(
            @PathVariable Long id,

            @RequestParam("date")
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
            LocalDate date,

            @RequestParam("activity")
            String activity,

            @RequestParam("hours")
            BigDecimal hours,

            @RequestParam(
                    value = "notes",
                    required = false
            )
            String notes,

            HttpSession session,
            RedirectAttributes redirectAttributes) {

        if (!temporadaAtivaSelecionada(session)) {

            redirectAttributes.addFlashAttribute(
                    "errorMessage",
                    "Historical Labor records are read-only."
            );

            return "redirect:/labor";
        }

        try {

            laborService.editarLabor(
                    id,
                    date,
                    activity,
                    hours,
                    notes
            );

            redirectAttributes.addFlashAttribute(
                    "successMessage",
                    "Labor record updated successfully."
            );

        } catch (IllegalArgumentException e) {

            redirectAttributes.addFlashAttribute(
                    "errorMessage",
                    e.getMessage()
            );

            return "redirect:/labor/edit/" + id;
        }

        return "redirect:/labor";
    }

    /*
     * =====================================================
     * DELETE LABOR
     * =====================================================
     */
    @PostMapping("/labor/delete/{id}")
    public String excluirLabor(
            @PathVariable Long id,
            HttpSession session,
            RedirectAttributes redirectAttributes) {

        if (!temporadaAtivaSelecionada(session)) {

            redirectAttributes.addFlashAttribute(
                    "errorMessage",
                    "Historical Labor records are read-only."
            );

            return "redirect:/labor";
        }

        try {

            laborService.excluirLabor(id);

            redirectAttributes.addFlashAttribute(
                    "successMessage",
                    "Labor record deleted successfully."
            );

        } catch (IllegalArgumentException e) {

            redirectAttributes.addFlashAttribute(
                    "errorMessage",
                    e.getMessage()
            );
        }

        return "redirect:/labor";
    }

    /*
     * =====================================================
     * CHECK ACTIVE SEASON
     * =====================================================
     */
    private boolean temporadaAtivaSelecionada(
            HttpSession session) {

        Season activeSeason = seasonService.getActiveSeason();

        if (activeSeason == null) {
            return false;
        }

        Long selectedSeasonId =
                (Long) session.getAttribute("selectedSeasonId");

        return selectedSeasonId == null ||
                selectedSeasonId.equals(activeSeason.getId());
    }
}