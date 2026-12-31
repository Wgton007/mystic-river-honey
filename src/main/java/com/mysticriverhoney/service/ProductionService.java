package com.mysticriverhoney.service;

import java.math.BigDecimal;
import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.mysticriverhoney.entity.Expenses;
import com.mysticriverhoney.entity.Production;
import com.mysticriverhoney.entity.Season;

import com.mysticriverhoney.repository.ExpensesRepository;
import com.mysticriverhoney.repository.ProductionRepository;

/*
 * Service responsavel pelas entradas de mel.
 *
 * Production registra a producao por temporada.
 * Expenses registra as compras de mel.
 * Products controla o estoque disponivel.
 */
@Service
public class ProductionService {

    private final ProductionRepository productionRepository;
    private final ExpensesRepository expensesRepository;
    private final SeasonService seasonService;
    private final HoneyStockService honeyStockService;

    /*
     * Injecao das dependencias utilizadas pelo Service.
     */
    public ProductionService(
            ProductionRepository productionRepository,
            ExpensesRepository expensesRepository,
            SeasonService seasonService,
            HoneyStockService honeyStockService) {

        this.productionRepository = productionRepository;
        this.expensesRepository = expensesRepository;
        this.seasonService = seasonService;
        this.honeyStockService = honeyStockService;
    }

    /*
     * Retorna todas as producoes cadastradas.
     */
    public List<Production> listarTodas() {

        return productionRepository.findAll();
    }

    /*
     * Consulta producoes de uma temporada especifica.
     */
    public List<Production> listarPorTemporada(Long seasonId) {

        return productionRepository.findBySeasonId(seasonId);
    }

    /*
     * Valida a quantidade de mel.
     */
    private void validarQuantidade(BigDecimal quantidade) {

        if (quantidade == null ||
                quantidade.compareTo(BigDecimal.ZERO) < 0) {

            throw new IllegalArgumentException(
                    "Honey quantity cannot be negative."
            );
        }

        if (quantidade.stripTrailingZeros().scale() > 2) {

            throw new IllegalArgumentException(
                    "Maximum two decimal places allowed."
            );
        }
    }

    /*
     * Substitui valores nulos por zero.
     * Isso ajuda na leitura dos registros antigos.
     */
    private BigDecimal valorOuZero(BigDecimal value) {

        return value == null ? BigDecimal.ZERO : value;
    }

    /*
     * =====================================================
     * HONEY SUMMARY BY SEASON
     * =====================================================
     *
     * Calcula producao e compras da temporada.
     * Nao modifica o estoque nem os registros.
     */
    @Transactional(readOnly = true)
    public HoneySummary calcularResumoPorTemporada(Long seasonId) {

        HoneySummary summary = new HoneySummary();

        List<Production> productions =
                productionRepository.findBySeasonId(seasonId);

        /*
         * Soma a producao e as compras historicas.
         */
        for (Production production : productions) {

            summary.lightProduced = summary.lightProduced.add(
                    valorOuZero(production.getLightHoneyProduced())
            );

            summary.darkProduced = summary.darkProduced.add(
                    valorOuZero(production.getDarkHoneyProduced())
            );

            summary.historicalPurchased =
                    summary.historicalPurchased.add(
                            valorOuZero(production.getHoneyPurchased())
                    );
        }

        /*
         * Consulta compras registradas em Expenses.
         */
        List<Expenses> expenses =
                expensesRepository
                        .findBySeasonIdOrderByDateDescIdDesc(seasonId);

        for (Expenses expense : expenses) {

            if (!"Honey Purchased".equalsIgnoreCase(
                    expense.getCategory())) {
                continue;
            }

            BigDecimal quantity =
                    valorOuZero(expense.getQuantity());

            String description = expense.getDescription();

            if ("Light Honey".equalsIgnoreCase(description)) {

                summary.lightPurchased =
                        summary.lightPurchased.add(quantity);

            } else if ("Dark Honey".equalsIgnoreCase(description)) {

                summary.darkPurchased =
                        summary.darkPurchased.add(quantity);

            } else {

                /*
                 * Mantem separadas as compras sem tipo.
                 */
                summary.unclassifiedPurchased =
                        summary.unclassifiedPurchased.add(quantity);
            }
        }

        return summary;
    }

    /*
     * =====================================================
     * SUMMARY DTO
     * =====================================================
     *
     * Guarda os valores apresentados na tela.
     */
    public static class HoneySummary {

        private BigDecimal lightProduced = BigDecimal.ZERO;
        private BigDecimal darkProduced = BigDecimal.ZERO;

        private BigDecimal lightPurchased = BigDecimal.ZERO;
        private BigDecimal darkPurchased = BigDecimal.ZERO;

        private BigDecimal historicalPurchased = BigDecimal.ZERO;
        private BigDecimal unclassifiedPurchased = BigDecimal.ZERO;

        public BigDecimal getLightProduced() {
            return lightProduced;
        }

        public BigDecimal getDarkProduced() {
            return darkProduced;
        }

        public BigDecimal getLightPurchased() {
            return lightPurchased;
        }

        public BigDecimal getDarkPurchased() {
            return darkPurchased;
        }

        public BigDecimal getHistoricalPurchased() {
            return historicalPurchased;
        }

        public BigDecimal getUnclassifiedPurchased() {
            return unclassifiedPurchased;
        }

        public BigDecimal getTotalProduced() {
            return lightProduced.add(darkProduced);
        }

        public BigDecimal getTotalPurchased() {

            return lightPurchased
                    .add(darkPurchased)
                    .add(historicalPurchased)
                    .add(unclassifiedPurchased);
        }

        public BigDecimal getTotalReceived() {

            return getTotalProduced().add(getTotalPurchased());
        }
    }

    /*
     * =====================================================
     * SAVE PRODUCTION
     * =====================================================
     *
     * 2024 e 2025: salva somente o registro historico.
     * Temporada ativa: salva e atualiza Products.
     *
     * Nenhum registro existente e apagado.
     */
    @Transactional
    public Production salvarProducao(
            Long seasonId,
            BigDecimal lightHoney,
            BigDecimal darkHoney,
            String notes) {

        if (seasonId == null) {

            throw new IllegalArgumentException(
                    "Season is required."
            );
        }

        /*
         * Busca a temporada informada no cadastro.
         */
        Season selectedSeason = seasonService
                .getSeasonById(seasonId)
                .orElseThrow(() -> new IllegalArgumentException(
                        "Season not found."
                ));

        Season activeSeason = seasonService.getActiveSeason();

        if (activeSeason == null) {

            throw new IllegalArgumentException(
                    "Active season not found."
            );
        }

        /*
         * Verifica se a temporada e a ativa.
         */
        boolean temporadaAtiva =
                selectedSeason.getId().equals(activeSeason.getId());

        /*
         * Permite registros historicos em 2024 e 2025.
         */
        boolean temporadaHistorica =
                selectedSeason.getYear() == 2024 ||
                selectedSeason.getYear() == 2025;

        if (!temporadaAtiva && !temporadaHistorica) {

            throw new IllegalArgumentException(
                    "Production is not allowed for this season."
            );
        }

        validarQuantidade(lightHoney);
        validarQuantidade(darkHoney);

        if (lightHoney.compareTo(BigDecimal.ZERO) == 0 &&
                darkHoney.compareTo(BigDecimal.ZERO) == 0) {

            throw new IllegalArgumentException(
                    "Enter a honey production quantity."
            );
        }

        /*
         * Cria um novo registro.
         * Nao modifica producoes ja cadastradas.
         */
        Production production = new Production();

        production.setSeasonId(selectedSeason.getId());

        production.setLightHoneyProduced(lightHoney);
        production.setDarkHoneyProduced(darkHoney);

        /*
         * Compras novas continuam em Expenses.
         */
        production.setHoneyPurchased(BigDecimal.ZERO);

        production.setNotes(notes);

        /*
         * Somente a temporada ativa atualiza Products.
         *
         * Producao historica nao altera o estoque
         * atual de Light Honey ou Dark Honey.
         */
        if (temporadaAtiva) {

            if (lightHoney.compareTo(BigDecimal.ZERO) > 0) {

                honeyStockService.adicionarMel(
                        1L,
                        lightHoney
                );
            }

            if (darkHoney.compareTo(BigDecimal.ZERO) > 0) {

                honeyStockService.adicionarMel(
                        2L,
                        darkHoney
                );
            }
        }

        /*
         * Salva a producao na temporada selecionada.
         */
        return productionRepository.save(production);
    }
}