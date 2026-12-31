package com.mysticriverhoney.service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.List;
import java.util.Set;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.mysticriverhoney.entity.Expenses;
import com.mysticriverhoney.entity.Season;
import com.mysticriverhoney.entity.Supplier;

import com.mysticriverhoney.repository.ExpensesRepository;
import com.mysticriverhoney.repository.SupplierRepository;

/*
 * =====================================================
 * MYSTIC RIVER HONEY
 * EXPENSES SERVICE
 * =====================================================
 *
 * Responsavel pelas regras de negocio das despesas.
 *
 * REGRAS PRINCIPAIS:
 *
 * 1. Labor nao representa despesa financeira.
 *
 * 2. Compras de mel:
 *    - Registram despesas.
 *    - Movimentam Products somente na temporada ativa.
 *
 * 3. Compras de Inventory:
 *    - Registram despesas.
 *    - Movimentam Inventory somente na temporada ativa.
 *
 * 4. Temporadas 2024 e 2025:
 *    - Permitem registros manuais.
 *    - Nao movimentam estoque atual.
 *
 * 5. Temporada 2026:
 *    - Mantem as operacoes normais.
 *
 * 6. Total Cost:
 *    - Preserva o valor realmente pago.
 *
 * 7. Unit Cost:
 *    - Pode ser calculado a partir do total.
 *
 * 8. Operacoes de escrita utilizam transacoes.
 *
 * =====================================================
 */

@Service
public class ExpensesService {

    /*
     * =====================================================
     * TEMPORADAS EDITAVEIS
     * =====================================================
     */

    private static final Set<Integer> EDITABLE_YEARS =
            Set.of(2024, 2025, 2026);

    /*
     * Categorias que nao movimentam estoque.
     */
    private static final Set<String> FINANCIAL_CATEGORIES =
            Set.of(
                    "Bees",
                    "Hive Medicine",
                    "Tools / Equipment",
                    "Supplies",
                    "Other"
            );

    /*
     * =====================================================
     * DEPENDENCIAS
     * =====================================================
     */

    private final ExpensesRepository expensesRepository;
    private final SupplierRepository supplierRepository;
    private final SeasonService seasonService;
    private final HoneyStockService honeyStockService;
    private final InventoryService inventoryService;

    /*
     * =====================================================
     * CONSTRUTOR
     * =====================================================
     */

    public ExpensesService(
            ExpensesRepository expensesRepository,
            SupplierRepository supplierRepository,
            SeasonService seasonService,
            HoneyStockService honeyStockService,
            InventoryService inventoryService) {

        this.expensesRepository = expensesRepository;
        this.supplierRepository = supplierRepository;
        this.seasonService = seasonService;
        this.honeyStockService = honeyStockService;
        this.inventoryService = inventoryService;
    }

    /*
     * =====================================================
     * CONSULTAS
     * =====================================================
     */

    @Transactional(readOnly = true)
    public List<Expenses> listarTodas() {

        return expensesRepository.findAll();
    }

    @Transactional(readOnly = true)
    public List<Expenses> listarPorTemporada(Long seasonId) {

        return expensesRepository
                .findBySeasonIdOrderByDateDescIdDesc(seasonId);
    }

    /*
     * =====================================================
     * TOTAL FINANCEIRO DA TEMPORADA
     * =====================================================
     *
     * Labor nao entra no calculo.
     */

    @Transactional(readOnly = true)
    public BigDecimal calcularTotalPorTemporada(Long seasonId) {

        BigDecimal total = BigDecimal.ZERO;

        for (Expenses expense : listarPorTemporada(seasonId)) {

            if ("Labor".equalsIgnoreCase(expense.getCategory())) {
                continue;
            }

            if (expense.getTotalCost() != null) {

                total = total.add(expense.getTotalCost());
            }
        }

        return total;
    }

    /*
     * =====================================================
     * FORNECEDORES
     * =====================================================
     */

    @Transactional(readOnly = true)
    public String buscarNomeFornecedor(Long supplierId) {

        if (supplierId == null) {
            return "";
        }

        return supplierRepository.findById(supplierId)
                .map(Supplier::getName)
                .orElse("Supplier not found");
    }

    /*
     * Busca um fornecedor existente.
     *
     * Se nao existir, cria um novo.
     */
    private Supplier obterOuCriarFornecedor(String supplierName) {

        if (supplierName == null ||
                supplierName.trim().isEmpty()) {

            return null;
        }

        String normalizedName = supplierName.trim();

        return supplierRepository
                .findByNameIgnoreCase(normalizedName)
                .orElseGet(() -> {

                    Supplier supplier = new Supplier();

                    supplier.setName(normalizedName);

                    return supplierRepository.save(supplier);
                });
    }

    /*
     * =====================================================
     * VALIDACOES FINANCEIRAS
     * =====================================================
     */

    private void validarValores(
            BigDecimal quantity,
            BigDecimal unitCost) {

        if (quantity == null ||
                quantity.compareTo(BigDecimal.ZERO) <= 0 ||
                quantity.stripTrailingZeros().scale() > 2) {

            throw new IllegalArgumentException(
                    "Invalid Quantity."
            );
        }

        if (unitCost == null ||
                unitCost.compareTo(BigDecimal.ZERO) < 0 ||
                unitCost.stripTrailingZeros().scale() > 2) {

            throw new IllegalArgumentException(
                    "Invalid Unit Cost."
            );
        }
    }

    /*
     * Calculo tradicional.
     *
     * Utilizado quando o usuario informa
     * diretamente o custo unitario.
     */
    private BigDecimal calcularTotal(
            BigDecimal quantity,
            BigDecimal unitCost) {

        return quantity
                .multiply(unitCost)
                .setScale(2, RoundingMode.HALF_UP);
    }

    /*
     * =====================================================
     * VALIDAR TOTAL INFORMADO
     * =====================================================
     *
     * O valor total informado pelo usuario
     * deve ser preservado.
     *
     * Nao pode ser negativo.
     *
     * Aceita no maximo duas casas decimais.
     */
    private BigDecimal validarTotal(BigDecimal totalCost) {

        if (totalCost == null ||
                totalCost.compareTo(BigDecimal.ZERO) < 0 ||
                totalCost.stripTrailingZeros().scale() > 2) {

            throw new IllegalArgumentException(
                    "Invalid Total Cost."
            );
        }

        return totalCost.setScale(
                2,
                RoundingMode.HALF_UP
        );
    }

    /*
     * =====================================================
     * TEMPORADAS
     * =====================================================
     */

    private Season obterTemporadaAtiva() {

        return seasonService.getActiveSeason();
    }

    /*
     * Permite manutencao nas temporadas
     * 2024, 2025 e 2026.
     *
     * Isso nao modifica o status da temporada.
     */
    public boolean temporadaPermiteDespesas(Season season) {

        return season != null
                && EDITABLE_YEARS.contains(season.getYear());
    }

    /*
     * Busca e valida a temporada selecionada.
     */
    private Season obterTemporadaParaDespesa(Long seasonId) {

        if (seasonId == null) {

            throw new IllegalArgumentException(
                    "Season ID is required."
            );
        }

        Season season = seasonService
                .getSeasonById(seasonId)
                .orElseThrow(() ->
                        new IllegalArgumentException(
                                "Season not found."
                        )
                );

        if (!temporadaPermiteDespesas(season)) {

            throw new IllegalArgumentException(
                    "Expenses are not allowed for this season."
            );
        }

        return season;
    }

    /*
     * Verifica se a despesa pertence
     * a uma temporada editavel.
     */
    private void validarTemporadaDaDespesa(Expenses expense) {

        obterTemporadaParaDespesa(expense.getSeasonId());
    }

    /*
     * =====================================================
     * IDENTIFICAR PRODUTO DE MEL
     * =====================================================
     */

    private Long identificarProdutoMel(Expenses expense) {

        if ("Light Honey".equalsIgnoreCase(
                expense.getDescription())) {

            return 1L;
        }

        if ("Dark Honey".equalsIgnoreCase(
                expense.getDescription())) {

            return 2L;
        }

        throw new IllegalArgumentException(
                "Unable to identify Honey Type."
        );
    }

    /*
     * =====================================================
     * MOVIMENTACAO DE ESTOQUE
     * =====================================================
     *
     * Somente despesas que ja movimentaram
     * estoque podem aplicar diferencas.
     *
     * Temporadas anteriores nao devem
     * alterar o estoque atual.
     */

    private void movimentarDiferencaEstoque(
            Expenses expense,
            BigDecimal diferenca) {

        if (!Boolean.TRUE.equals(
                expense.getStockMovementApplied())) {

            return;
        }

        if (diferenca.compareTo(BigDecimal.ZERO) == 0) {
            return;
        }

        /*
         * Protecao adicional:
         *
         * Somente a temporada ativa pode
         * movimentar o estoque atual.
         */
        Season activeSeason = obterTemporadaAtiva();

        if (!activeSeason.getId().equals(
                expense.getSeasonId())) {

            return;
        }

        String category = expense.getCategory();

        /*
         * HONEY PURCHASED
         */
        if ("Honey Purchased".equals(category)) {

            Long productId = identificarProdutoMel(expense);

            if (diferenca.compareTo(BigDecimal.ZERO) > 0) {

                honeyStockService.adicionarMel(
                        productId,
                        diferenca
                );

            } else {

                honeyStockService.descontarMel(
                        productId,
                        diferenca.abs()
                );
            }

            return;
        }

        /*
         * INVENTORY ITEM / BOTTLING
         */
        if ("Inventory Item".equals(category) ||
                "Bottling".equals(category)) {

            Long inventoryItemId =
                    expense.getInventoryItemId();

            if (inventoryItemId == null) {
                return;
            }

            if (diferenca.compareTo(BigDecimal.ZERO) > 0) {

                inventoryService.adicionarQuantidade(
                        inventoryItemId,
                        diferenca
                );

            } else {

                inventoryService.descontarQuantidade(
                        inventoryItemId,
                        diferenca.abs()
                );
            }
        }
    }

    /*
     * =====================================================
     * BUSCAR DESPESA
     * =====================================================
     */

    @Transactional(readOnly = true)
    public Expenses buscarPorId(Long id) {

        if (id == null) {

            throw new IllegalArgumentException(
                    "Expense ID is required."
            );
        }

        Expenses expense = expensesRepository
                .findById(id)
                .orElseThrow(() ->
                        new IllegalArgumentException(
                                "Expense not found."
                        )
                );

        validarTemporadaDaDespesa(expense);

        return expense;
    }

    /*
     * =====================================================
     * EDITAR DESPESA
     * =====================================================
     *
     * Mantem o comportamento de edicao existente.
     *
     * Nao altera os indicadores historicos.
     */

    @Transactional
    public Expenses editarDespesa(
            Long id,
            LocalDate date,
            String description,
            BigDecimal quantity,
            BigDecimal unitCost,
            String supplierName,
            String notes) {

        if (date == null) {

            throw new IllegalArgumentException(
                    "Date is required."
            );
        }

        validarValores(quantity, unitCost);

        Expenses expense = expensesRepository
                .findByIdForUpdate(id)
                .orElseThrow(() ->
                        new IllegalArgumentException(
                                "Expense not found."
                        )
                );

        validarTemporadaDaDespesa(expense);

        if ("Labor".equalsIgnoreCase(
                expense.getCategory())) {

            throw new IllegalArgumentException(
                    "Labor must be managed separately."
            );
        }

        /*
         * Em compras de mel, a descricao
         * identifica Light Honey ou Dark Honey.
         */
        if (!"Honey Purchased".equals(
                expense.getCategory())) {

            if (description == null ||
                    description.trim().isEmpty()) {

                throw new IllegalArgumentException(
                        "Description is required."
                );
            }

            expense.setDescription(description.trim());
        }

        BigDecimal quantidadeOriginal =
                expense.getQuantity();

        BigDecimal diferenca =
                quantity.subtract(quantidadeOriginal);

        movimentarDiferencaEstoque(
                expense,
                diferenca
        );

        Supplier supplier =
                obterOuCriarFornecedor(supplierName);

        expense.setDate(date.atStartOfDay());
        expense.setQuantity(quantity);
        expense.setCost(unitCost);

        expense.setTotalCost(
                calcularTotal(quantity, unitCost)
        );

        expense.setNotes(notes);

        expense.setSupplierId(
                supplier == null
                        ? null
                        : supplier.getId()
        );

        return expensesRepository.save(expense);
    }

    /*
     * =====================================================
     * EXCLUIR DESPESA
     * =====================================================
     */

    @Transactional
    public void excluirDespesa(Long id) {

        Expenses expense = expensesRepository
                .findByIdForUpdate(id)
                .orElseThrow(() ->
                        new IllegalArgumentException(
                                "Expense not found."
                        )
                );

        validarTemporadaDaDespesa(expense);

        if ("Labor".equalsIgnoreCase(
                expense.getCategory())) {

            throw new IllegalArgumentException(
                    "Labor must be managed separately."
            );
        }

        /*
         * Reverte estoque somente quando
         * a movimentacao original foi aplicada
         * na temporada ativa.
         */
        movimentarDiferencaEstoque(
                expense,
                expense.getQuantity().negate()
        );

        expensesRepository.delete(expense);
    }

    /*
     * =====================================================
     * COMPRA DE MEL
     * =====================================================
     *
     * Metodo sem seasonId preservado
     * para compatibilidade.
     */

    @Transactional
    public Expenses salvarCompraMel(
            LocalDate date,
            Long productId,
            BigDecimal quantity,
            BigDecimal unitCost,
            String supplierName,
            String notes) {

        return salvarCompraMel(
                obterTemporadaAtiva().getId(),
                date,
                productId,
                quantity,
                unitCost,
                supplierName,
                notes
        );
    }

    /*
     * Compra de mel com temporada selecionada.
     */
    @Transactional
    public Expenses salvarCompraMel(
            Long seasonId,
            LocalDate date,
            Long productId,
            BigDecimal quantity,
            BigDecimal unitCost,
            String supplierName,
            String notes) {

        if (date == null) {

            throw new IllegalArgumentException(
                    "Date is required."
            );
        }

        if (productId == null ||
                (!productId.equals(1L) &&
                 !productId.equals(2L))) {

            throw new IllegalArgumentException(
                    "Invalid Honey Type."
            );
        }

        validarValores(quantity, unitCost);

        Season season =
                obterTemporadaParaDespesa(seasonId);

        Supplier supplier =
                obterOuCriarFornecedor(supplierName);

        Expenses expense = new Expenses();

        expense.setHistoricalRecord(false);
        expense.setStockMovementApplied(false);

        expense.setSeasonId(season.getId());
        expense.setDate(date.atStartOfDay());
        expense.setCategory("Honey Purchased");

        String honeyType = productId.equals(1L)
                ? "Light Honey"
                : "Dark Honey";

        expense.setDescription(honeyType);
        expense.setLaborCategory(null);
        expense.setQuantity(quantity);
        expense.setUnit("lb");
        expense.setCost(unitCost);

        expense.setTotalCost(
                calcularTotal(quantity, unitCost)
        );

        expense.setNotes(notes);
        expense.setInventoryItemId(null);

        if (supplier != null) {

            expense.setSupplierId(supplier.getId());
        }

        /*
         * Somente compras da temporada ativa
         * aumentam o saldo atual de mel.
         */
        if (obterTemporadaAtiva().getId().equals(
                season.getId())) {

            honeyStockService.adicionarMel(
                    productId,
                    quantity
            );

            expense.setStockMovementApplied(true);
        }

        return expensesRepository.save(expense);
    }

    /*
     * =====================================================
     * DESPESA FINANCEIRA GERAL
     * =====================================================
     */

    @Transactional
    public Expenses salvarDespesaGeral(
            LocalDate date,
            String category,
            String description,
            BigDecimal quantity,
            String unit,
            BigDecimal unitCost,
            String supplierName,
            String notes) {

        return salvarDespesaGeral(
                obterTemporadaAtiva().getId(),
                date,
                category,
                description,
                quantity,
                unit,
                unitCost,
                supplierName,
                notes
        );
    }

    /*
     * Despesa geral na temporada selecionada.
     */
    @Transactional
    public Expenses salvarDespesaGeral(
            Long seasonId,
            LocalDate date,
            String category,
            String description,
            BigDecimal quantity,
            String unit,
            BigDecimal unitCost,
            String supplierName,
            String notes) {

        if (date == null) {

            throw new IllegalArgumentException(
                    "Date is required."
            );
        }

        if (category == null ||
                !FINANCIAL_CATEGORIES.contains(category)) {

            throw new IllegalArgumentException(
                    "Invalid financial category."
            );
        }

        if (description == null ||
                description.trim().isEmpty()) {

            throw new IllegalArgumentException(
                    "Description is required."
            );
        }

        if (unit == null ||
                unit.trim().isEmpty()) {

            throw new IllegalArgumentException(
                    "Unit is required."
            );
        }

        validarValores(quantity, unitCost);

        Season season =
                obterTemporadaParaDespesa(seasonId);

        Supplier supplier =
                obterOuCriarFornecedor(supplierName);

        Expenses expense = new Expenses();

        expense.setHistoricalRecord(false);
        expense.setStockMovementApplied(false);

        expense.setSeasonId(season.getId());
        expense.setDate(date.atStartOfDay());
        expense.setCategory(category);
        expense.setDescription(description.trim());
        expense.setLaborCategory(null);
        expense.setQuantity(quantity);
        expense.setUnit(unit.trim());
        expense.setCost(unitCost);

        expense.setTotalCost(
                calcularTotal(quantity, unitCost)
        );

        expense.setNotes(notes);
        expense.setInventoryItemId(null);

        if (supplier != null) {

            expense.setSupplierId(supplier.getId());
        }

        return expensesRepository.save(expense);
    }

    /*
     * =====================================================
     * COMPRA DE INVENTORY
     * =====================================================
     *
     * Metodo antigo preservado.
     */

    @Transactional
    public Expenses salvarCompraInventory(
            LocalDate date,
            String category,
            String description,
            Long inventoryItemId,
            BigDecimal quantity,
            String unit,
            BigDecimal unitCost,
            String supplierName,
            String notes) {

        return salvarCompraInventory(
                obterTemporadaAtiva().getId(),
                date,
                category,
                description,
                inventoryItemId,
                quantity,
                unit,
                unitCost,
                supplierName,
                notes
        );
    }

    /*
     * Metodo antigo com seasonId.
     *
     * Continua funcionando para outros
     * Controllers que utilizem essa assinatura.
     */
    @Transactional
    public Expenses salvarCompraInventory(
            Long seasonId,
            LocalDate date,
            String category,
            String description,
            Long inventoryItemId,
            BigDecimal quantity,
            String unit,
            BigDecimal unitCost,
            String supplierName,
            String notes) {

        return salvarCompraInventoryComTotal(
                seasonId,
                date,
                category,
                description,
                inventoryItemId,
                quantity,
                unit,
                unitCost,
                null,
                supplierName,
                notes
        );
    }

    /*
     * =====================================================
     * NOVA COMPRA COM TOTAL INFORMADO
     * =====================================================
     *
     * George informa:
     *
     * - Quantity
     * - Total Cost
     *
     * O sistema calcula:
     *
     * Unit Cost = Total Cost / Quantity
     *
     * IMPORTANTE:
     *
     * O valor total pago e preservado.
     *
     * O custo unitario e arredondado para
     * duas casas decimais.
     *
     * O estoque so aumenta quando
     * a temporada selecionada e a ativa.
     */

    @Transactional
    public Expenses salvarCompraInventoryComTotal(
            Long seasonId,
            LocalDate date,
            String category,
            String description,
            Long inventoryItemId,
            BigDecimal quantity,
            String unit,
            BigDecimal unitCost,
            BigDecimal totalCost,
            String supplierName,
            String notes) {

        /*
         * =============================================
         * VALIDACOES
         * =============================================
         */

        if (date == null) {

            throw new IllegalArgumentException(
                    "Date is required."
            );
        }

        if (!"Inventory Item".equals(category) &&
                !"Bottling".equals(category)) {

            throw new IllegalArgumentException(
                    "Invalid Inventory category."
            );
        }

        if ("Inventory Item".equals(category) &&
                inventoryItemId == null) {

            throw new IllegalArgumentException(
                    "Inventory Item is required."
            );
        }

        if (description == null ||
                description.trim().isEmpty()) {

            throw new IllegalArgumentException(
                    "Description is required."
            );
        }

        if (unit == null ||
                unit.trim().isEmpty()) {

            throw new IllegalArgumentException(
                    "Unit is required."
            );
        }

        if (quantity == null ||
                quantity.compareTo(BigDecimal.ZERO) <= 0 ||
                quantity.stripTrailingZeros().scale() > 2) {

            throw new IllegalArgumentException(
                    "Invalid Quantity."
            );
        }

        /*
         * =============================================
         * CALCULAR VALORES
         * =============================================
         */

        BigDecimal finalUnitCost;
        BigDecimal finalTotalCost;

        if (totalCost != null) {

            /*
             * Novo formulario:
             *
             * Preserva o valor total informado.
             */
            finalTotalCost = validarTotal(totalCost);

            finalUnitCost = finalTotalCost.divide(
                    quantity,
                    2,
                    RoundingMode.HALF_UP
            );

        } else {

            /*
             * Compatibilidade com formularios antigos.
             */
            validarValores(quantity, unitCost);

            finalUnitCost = unitCost;

            finalTotalCost = calcularTotal(
                    quantity,
                    unitCost
            );
        }

        /*
         * =============================================
         * TEMPORADA E FORNECEDOR
         * =============================================
         */

        Season season =
                obterTemporadaParaDespesa(seasonId);

        Supplier supplier =
                obterOuCriarFornecedor(supplierName);

        /*
         * =============================================
         * CRIAR DESPESA
         * =============================================
         */

        Expenses expense = new Expenses();

        expense.setHistoricalRecord(false);
        expense.setStockMovementApplied(false);

        expense.setSeasonId(season.getId());
        expense.setDate(date.atStartOfDay());
        expense.setCategory(category);
        expense.setDescription(description.trim());
        expense.setLaborCategory(null);
        expense.setQuantity(quantity);
        expense.setUnit(unit.trim());

        expense.setCost(finalUnitCost);

        /*
         * Preserva o valor realmente pago.
         */
        expense.setTotalCost(finalTotalCost);

        expense.setNotes(notes);
        expense.setInventoryItemId(inventoryItemId);

        if (supplier != null) {

            expense.setSupplierId(supplier.getId());
        }

        /*
         * =============================================
         * MOVIMENTAR INVENTORY
         * =============================================
         *
         * Somente a temporada ativa.
         *
         * Compras de 2024 e 2025 nao alteram
         * o estoque atual.
         */

        boolean temporadaAtiva =
                obterTemporadaAtiva().getId().equals(
                        season.getId()
                );

        if (temporadaAtiva &&
                inventoryItemId != null) {

            inventoryService.validarUnidade(
                    inventoryItemId,
                    unit
            );

            inventoryService.adicionarQuantidade(
                    inventoryItemId,
                    quantity
            );

            expense.setStockMovementApplied(true);
        }

        /*
         * =============================================
         * SALVAR
         * =============================================
         */

        return expensesRepository.save(expense);
    }
}