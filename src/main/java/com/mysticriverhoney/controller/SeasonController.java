package com.mysticriverhoney.controller;

import com.mysticriverhoney.entity.Season;
import com.mysticriverhoney.service.SeasonService;

import jakarta.servlet.http.HttpSession;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;

/*
 * =====================================================
 * MYSTIC RIVER HONEY MANAGEMENT SYSTEM
 * SEASON CONTROLLER
 * =====================================================
 *
 * Responsavel pela navegacao e selecao das temporadas.
 *
 * REGRAS DE NEGOCIO:
 *
 * 1. A temporada 2026 permanece como temporada ativa.
 *
 * 2. As temporadas 2024, 2025 e 2026 podem ser
 *    selecionadas para operacoes manuais.
 *
 * 3. Temporadas anteriores a 2024 permanecem
 *    disponiveis somente para consulta em Reports.
 *
 * 4. A temporada selecionada fica armazenada
 *    na sessao do usuario.
 *
 * 5. Selecionar uma temporada NAO modifica
 *    seu status no banco de dados.
 *
 * 6. Este Controller NAO altera:
 *
 *    - Customers
 *    - Sales
 *    - SaleItem
 *    - Production
 *    - Products
 *    - Inventory
 *    - Expenses
 *    - Labor
 *    - HistoricalFinancialRecord
 *
 * 7. Os dados cadastrados por George em 2026
 *    devem ser preservados integralmente.
 *
 * =====================================================
 */

@Controller
public class SeasonController {

    /*
     * Service responsavel por consultar
     * as temporadas no banco de dados.
     */
    private final SeasonService seasonService;

    /*
     * =====================================================
     * CONSTRUTOR
     * =====================================================
     *
     * O Spring Boot injeta automaticamente
     * o SeasonService.
     */
    public SeasonController(SeasonService seasonService) {

        this.seasonService = seasonService;
    }

    /*
     * =====================================================
     * VALIDAR TEMPORADA SELECIONAVEL
     * =====================================================
     *
     * Define quais temporadas podem ser selecionadas
     * para operacoes manuais.
     *
     * 2024 - Permitida
     * 2025 - Permitida
     * 2026 - Permitida
     *
     * 2023 e anteriores - Somente Reports.
     *
     * IMPORTANTE:
     *
     * Esta verificacao nao modifica o banco.
     * Apenas permite ou impede a selecao.
     */
    private boolean temporadaPodeSerSelecionada(Season season) {

        /*
         * Evita erro caso a temporada nao exista.
         */
        if (season == null) {
            return false;
        }

        /*
         * Recupera o ano da temporada.
         */
        int year = season.getYear();

        /*
         * Permite selecionar somente
         * as temporadas de 2024 a 2026.
         */
        return year >= 2024 && year <= 2026;
    }

    /*
     * =====================================================
     * LISTAR TEMPORADAS
     * =====================================================
     *
     * URL:
     *
     * GET /seasons
     *
     * Exibe todas as temporadas cadastradas.
     *
     * A temporada ativa e utilizada como padrao.
     *
     * Se existir uma temporada selecionada
     * na sessao, ela sera recuperada.
     */
    @GetMapping("/seasons")
    public String showSeasons(
            Model model,
            HttpSession session) {

        /*
         * Busca a temporada ativa no banco.
         *
         * Atualmente: 2026.
         */
        Season activeSeason = seasonService.getActiveSeason();

        /*
         * Recupera o ID da temporada
         * anteriormente selecionada.
         */
        Long selectedSeasonId =
                (Long) session.getAttribute("selectedSeasonId");

        /*
         * Por padrao, selecionamos
         * a temporada ativa.
         */
        Season selectedSeason = activeSeason;

        /*
         * Caso exista uma temporada salva
         * na sessao, tentamos recupera-la.
         */
        if (selectedSeasonId != null) {

            selectedSeason = seasonService
                    .getSeasonById(selectedSeasonId)
                    .orElse(activeSeason);
        }

        /*
         * Se a temporada selecionada nao estiver
         * entre 2024 e 2026, voltamos para
         * a temporada ativa.
         *
         * Isso tambem protege contra sessoes
         * antigas ou invalidas.
         */
        if (!temporadaPodeSerSelecionada(selectedSeason)) {

            selectedSeason = activeSeason;
        }

        /*
         * Atualiza a sessao com o ID
         * da temporada selecionada.
         *
         * Outros Controllers podem utilizar
         * este atributo para identificar
         * a temporada escolhida.
         */
        session.setAttribute(
                "selectedSeasonId",
                selectedSeason.getId()
        );

        /*
         * Envia todas as temporadas
         * cadastradas para a pagina HTML.
         */
        model.addAttribute(
                "seasons",
                seasonService.getAllSeasons()
        );

        /*
         * Envia a temporada ativa.
         *
         * Atualmente: 2026.
         */
        model.addAttribute(
                "activeSeason",
                activeSeason
        );

        /*
         * Envia a temporada selecionada.
         *
         * Pode ser 2024, 2025 ou 2026.
         */
        model.addAttribute(
                "selectedSeason",
                selectedSeason
        );

        /*
         * Abre a pagina:
         *
         * templates/seasons.html
         */
        return "seasons";
    }

    /*
     * =====================================================
     * SELECIONAR TEMPORADA
     * =====================================================
     *
     * URL:
     *
     * POST /seasons/view/{id}
     *
     * Exemplos:
     *
     * /seasons/view/22 -> 2024
     * /seasons/view/23 -> 2025
     * /seasons/view/24 -> 2026
     *
     * IMPORTANTE:
     *
     * Este metodo apenas altera a temporada
     * selecionada na sessao.
     *
     * Nenhuma informacao financeira,
     * operacional ou historica e modificada.
     */
    @PostMapping("/seasons/view/{id}")
    public String viewSeason(
            @PathVariable Long id,
            HttpSession session) {

        /*
         * Busca a temporada solicitada.
         */
        Season season = seasonService
                .getSeasonById(id)
                .orElseThrow(() ->
                        new IllegalArgumentException(
                                "Season not found: " + id
                        )
                );

        /*
         * Verifica se a temporada pode
         * ser selecionada.
         *
         * Temporadas anteriores a 2024
         * continuam bloqueadas para
         * selecao operacional.
         */
        if (!temporadaPodeSerSelecionada(season)) {

            return "redirect:/seasons";
        }

        /*
         * Salva o ID da temporada escolhida
         * na sessao do usuario.
         *
         * NAO modifica o status no banco.
         */
        session.setAttribute(
                "selectedSeasonId",
                season.getId()
        );

        /*
         * Retorna para a lista de temporadas.
         */
        return "redirect:/seasons";
    }

    /*
     * =====================================================
     * RETORNAR PARA TEMPORADA ATIVA
     * =====================================================
     *
     * URL:
     *
     * POST /seasons/current
     *
     * Permite retornar rapidamente
     * para a temporada ativa.
     *
     * Atualmente: 2026.
     */
    @PostMapping("/seasons/current")
    public String returnToCurrentSeason(
            HttpSession session) {

        /*
         * Busca a temporada ativa.
         */
        Season activeSeason = seasonService.getActiveSeason();

        /*
         * Atualiza a sessao para utilizar
         * novamente a temporada ativa.
         */
        session.setAttribute(
                "selectedSeasonId",
                activeSeason.getId()
        );

        /*
         * Retorna para a pagina de temporadas.
         */
        return "redirect:/seasons";
    }
}