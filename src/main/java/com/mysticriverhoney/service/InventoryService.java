package com.mysticriverhoney.service;

import java.math.BigDecimal;
import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.mysticriverhoney.entity.InventoryItem;
import com.mysticriverhoney.repository.InventoryRepository;

/*
 * Service responsavel pelo gerenciamento
 * de Inventory do Mystic River Honey.
 *
 * Inventory:
 * - Jarras
 * - Tampas
 * - Materiais
 *
 * Products:
 * - Light Honey
 * - Dark Honey
 */
@Service
public class InventoryService {

    private final InventoryRepository inventoryRepository;

    public InventoryService(
            InventoryRepository inventoryRepository) {

        this.inventoryRepository = inventoryRepository;
    }

    /*
     * Lista os itens existentes.
     *
     * Os registros antigos de Honey sao
     * preservados no banco.
     */
    @Transactional(readOnly = true)
    public List<InventoryItem> listarTodos() {

        return inventoryRepository.findAll();
    }

    /*
     * Busca um item pelo ID.
     */
    @Transactional(readOnly = true)
    public InventoryItem buscarPorId(Long id) {

        if (id == null) {
            throw new IllegalArgumentException(
                    "Inventory Item ID is required."
            );
        }

        return inventoryRepository.findById(id)
                .orElseThrow(() ->
                        new IllegalArgumentException(
                                "Inventory Item not found."
                        )
                );
    }

    /*
     * Cadastra um novo item.
     *
     * Nao permite cadastrar Honey.
     */
    @Transactional
    public InventoryItem cadastrarItem(
            String name,
            String category,
            BigDecimal quantity,
            String unit,
            String notes) {

        validarTexto(name, "Item Name", 100);
        validarTexto(category, "Category", 50);
        validarTexto(unit, "Unit", 20);
        validarQuantidadeNaoNegativa(quantity);

        String nomeLimpo = name.trim();
        String categoriaLimpa = category.trim();
        String unidadeLimpa = unit.trim();

        validarNaoEhHoney(nomeLimpo, categoriaLimpa);

        /*
         * Evita duplicar itens com o mesmo nome.
         */
        boolean nomeExiste = inventoryRepository.findAll()
                .stream()
                .anyMatch(item ->
                        item.getName() != null &&
                        item.getName().equalsIgnoreCase(nomeLimpo)
                );

        if (nomeExiste) {
            throw new IllegalArgumentException(
                    "An Inventory Item with this name already exists."
            );
        }

        InventoryItem item = new InventoryItem();

        item.setName(nomeLimpo);
        item.setCategory(categoriaLimpa);
        item.setQuantity(quantity);
        item.setUnit(unidadeLimpa);
        item.setNotes(notes);

        return inventoryRepository.save(item);
    }

    /*
     * Atualiza um item existente.
     *
     * Nome e unidade permanecem protegidos,
     * pois podem ser utilizados por Sales
     * e Expenses.
     */
    @Transactional
    public InventoryItem atualizarItem(
            Long id,
            String category,
            BigDecimal quantity,
            String notes) {

        if (id == null) {
            throw new IllegalArgumentException(
                    "Inventory Item ID is required."
            );
        }

        validarTexto(category, "Category", 50);
        validarQuantidadeNaoNegativa(quantity);

        /*
         * Bloqueia o registro durante a edicao.
         */
        InventoryItem item = inventoryRepository
                .findByIdForUpdate(id)
                .orElseThrow(() ->
                        new IllegalArgumentException(
                                "Inventory Item not found."
                        )
                );

        validarNaoEhHoney(
                item.getName(),
                item.getCategory()
        );

        validarNaoEhHoney(
                item.getName(),
                category
        );

        /*
         * Preserva nome e unidade.
         */
        item.setCategory(category.trim());
        item.setQuantity(quantity);
        item.setNotes(notes);

        return inventoryRepository.save(item);
    }

    /*
     * Confirma que a unidade informada
     * corresponde a unidade cadastrada.
     */
    @Transactional(readOnly = true)
    public void validarUnidade(
            Long inventoryItemId,
            String unit) {

        if (inventoryItemId == null) {
            throw new IllegalArgumentException(
                    "Inventory Item is required."
            );
        }

        InventoryItem item = inventoryRepository
                .findById(inventoryItemId)
                .orElseThrow(() ->
                        new IllegalArgumentException(
                                "Inventory Item not found."
                        )
                );

        if (unit == null ||
                !item.getUnit().equalsIgnoreCase(unit.trim())) {

            throw new IllegalArgumentException(
                    "Unit must match the Inventory Item unit: "
                    + item.getUnit()
            );
        }
    }

    /*
     * Acrescenta quantidade ao estoque.
     *
     * Utilizado pelas compras em Expenses.
     */
    @Transactional
    public void adicionarQuantidade(
            Long inventoryItemId,
            BigDecimal quantity) {

        if (inventoryItemId == null) {
            throw new IllegalArgumentException(
                    "Inventory Item is required."
            );
        }

        validarQuantidadePositiva(quantity);

        InventoryItem item = inventoryRepository
                .findByIdForUpdate(inventoryItemId)
                .orElseThrow(() ->
                        new IllegalArgumentException(
                                "Inventory Item not found."
                        )
                );

        validarNaoEhHoney(
                item.getName(),
                item.getCategory()
        );

        BigDecimal quantidadeAtual =
                item.getQuantity() == null
                        ? BigDecimal.ZERO
                        : item.getQuantity();

        item.setQuantity(
                quantidadeAtual.add(quantity)
        );

        inventoryRepository.save(item);
    }

    /*
 * =====================================================
 * DESCONTAR INVENTORY QUANTITY
 * =====================================================
 *
 * Utilizado para:
 * - Corrigir compras em Expenses.
 * - Reverter compras excluidas.
 *
 * Nunca permite estoque negativo.
 */
@Transactional
public void descontarQuantidade(
        Long inventoryItemId,
        BigDecimal quantity) {

    /*
     * Valida o ID.
     */
    if (inventoryItemId == null) {
        throw new IllegalArgumentException(
                "Inventory Item is required."
        );
    }

    /*
     * Quantidade precisa ser positiva.
     */
    validarQuantidadePositiva(quantity);

    /*
     * Bloqueia o item durante a operacao.
     */
    InventoryItem item = inventoryRepository
            .findByIdForUpdate(inventoryItemId)
            .orElseThrow(() ->
                    new IllegalArgumentException(
                            "Inventory Item not found."
                    )
            );

    /*
     * Honey nao pertence ao Inventory.
     */
    validarNaoEhHoney(
            item.getName(),
            item.getCategory()
    );

    /*
     * Consulta o saldo atual.
     */
    BigDecimal quantidadeAtual =
            item.getQuantity() == null
                    ? BigDecimal.ZERO
                    : item.getQuantity();

    /*
     * Calcula o saldo apos o desconto.
     */
    BigDecimal novaQuantidade =
            quantidadeAtual.subtract(quantity);

    /*
     * Impede estoque negativo.
     */
    if (novaQuantidade.compareTo(BigDecimal.ZERO) < 0) {
        throw new IllegalArgumentException(
                "Insufficient Inventory Quantity."
        );
    }

    /*
     * Atualiza o estoque.
     */
    item.setQuantity(novaQuantidade);

    inventoryRepository.save(item);
}


    /*
     * Valida campos obrigatorios.
     */
    private void validarTexto(
            String texto,
            String campo,
            int tamanhoMaximo) {

        if (texto == null || texto.trim().isEmpty()) {
            throw new IllegalArgumentException(
                    campo + " is required."
            );
        }

        if (texto.trim().length() > tamanhoMaximo) {
            throw new IllegalArgumentException(
                    campo + " is too long."
            );
        }
    }

    /*
     * Quantidade pode ser zero,
     * mas nunca negativa.
     */
    private void validarQuantidadeNaoNegativa(
            BigDecimal quantity) {

        if (quantity == null ||
                quantity.compareTo(BigDecimal.ZERO) < 0 ||
                quantity.stripTrailingZeros().scale() > 2) {

            throw new IllegalArgumentException(
                    "Invalid Inventory Quantity."
            );
        }
    }

    /*
     * Compras exigem quantidade positiva.
     */
    private void validarQuantidadePositiva(
            BigDecimal quantity) {

        validarQuantidadeNaoNegativa(quantity);

        if (quantity.compareTo(BigDecimal.ZERO) <= 0) {
            throw new IllegalArgumentException(
                    "Inventory Quantity must be greater than zero."
            );
        }
    }

    /*
     * Impede que Honey seja gerenciado
     * pelo modulo Inventory.
     */
    private void validarNaoEhHoney(
            String name,
            String category) {

        if ("Light Honey".equalsIgnoreCase(name) ||
                "Dark Honey".equalsIgnoreCase(name) ||
                "Honey".equalsIgnoreCase(category)) {

            throw new IllegalArgumentException(
                    "Honey must be managed in Products."
            );
        }
    }
}