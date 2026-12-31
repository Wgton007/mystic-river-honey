package com.mysticriverhoney.service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.mysticriverhoney.entity.Product;
import com.mysticriverhoney.entity.HoneyStockAdjustment;

import com.mysticriverhoney.repository.ProductRepository;
import com.mysticriverhoney.repository.HoneyStockAdjustmentRepository;

/*
 * =====================================================
 * MYSTIC RIVER HONEY
 * HONEY STOCK ADJUSTMENT SERVICE
 * =====================================================
 *
 * Responsavel pelos ajustes manuais
 * do estoque de mel.
 *
 * REGRAS:
 *
 * 1. Light Honey e Dark Honey ficam em Products.
 *
 * 2. Ajustes positivos aumentam o saldo.
 *
 * 3. Ajustes negativos diminuem o saldo.
 *
 * 4. O estoque nunca pode ficar negativo.
 *
 * 5. Todo ajuste precisa de um motivo.
 *
 * 6. O saldo anterior e posterior sao registrados.
 *
 * 7. Products e historico sao atualizados
 *    dentro da mesma transacao.
 *
 * 8. Nao cria Expenses, Sales ou Production.
 *
 * 9. Nao movimenta Inventory.
 *
 * =====================================================
 */

@Service
public class HoneyStockAdjustmentService {

    /*
     * =====================================================
     * REPOSITORIES
     * =====================================================
     */

    private final ProductRepository productRepository;

    private final HoneyStockAdjustmentRepository
            adjustmentRepository;

    /*
     * =====================================================
     * CONSTRUCTOR
     * =====================================================
     */

    public HoneyStockAdjustmentService(
            ProductRepository productRepository,
            HoneyStockAdjustmentRepository adjustmentRepository) {

        this.productRepository = productRepository;
        this.adjustmentRepository = adjustmentRepository;
    }

    /*
     * =====================================================
     * VALIDAR PRODUTO DE MEL
     * =====================================================
     *
     * Confere o nome do produto carregado
     * do banco de dados.
     *
     * Nao depende de IDs fixos.
     */

    private void validarProdutoMel(Product product) {

        if (product == null) {

            throw new IllegalArgumentException(
                    "Honey product not found."
            );
        }

        String name = product.getName();

        if (name == null ||
                (!"Light Honey".equalsIgnoreCase(name.trim())
                && !"Dark Honey".equalsIgnoreCase(name.trim()))) {

            throw new IllegalArgumentException(
                    "Only Light Honey and Dark Honey can be adjusted."
            );
        }

        /*
         * Confere a unidade utilizada.
         */

        if (product.getUnit() == null ||
                !"lb".equalsIgnoreCase(
                        product.getUnit().trim()
                )) {

            throw new IllegalArgumentException(
                    "Honey unit must be lb."
            );
        }
    }

    /*
     * =====================================================
     * VALIDAR QUANTIDADE DO AJUSTE
     * =====================================================
     *
     * Exemplos:
     *
     *  5.00 = adicionar 5 lb.
     * -3.00 = retirar 3 lb.
     *
     * Zero nao representa um ajuste.
     */

    private void validarQuantidade(BigDecimal quantity) {

        if (quantity == null) {

            throw new IllegalArgumentException(
                    "Adjustment quantity is required."
            );
        }

        if (quantity.compareTo(BigDecimal.ZERO) == 0) {

            throw new IllegalArgumentException(
                    "Adjustment quantity cannot be zero."
            );
        }

        if (quantity.stripTrailingZeros().scale() > 2) {

            throw new IllegalArgumentException(
                    "Adjustment quantity cannot exceed two decimal places."
            );
        }
    }

    /*
     * =====================================================
     * VALIDAR MOTIVO
     * =====================================================
     */

    private String validarMotivo(String reason) {

        if (reason == null || reason.isBlank()) {

            throw new IllegalArgumentException(
                    "Adjustment reason is required."
            );
        }

        String normalizedReason = reason.trim();

        if (normalizedReason.length() > 500) {

            throw new IllegalArgumentException(
                    "Adjustment reason cannot exceed 500 characters."
            );
        }

        return normalizedReason;
    }

    /*
     * =====================================================
     * CONSULTAR HISTORICO COMPLETO
     * =====================================================
     *
     * Apenas consulta registros.
     */

    @Transactional(readOnly = true)
    public List<HoneyStockAdjustment> listarHistorico() {

        return adjustmentRepository
                .findAllByOrderByCreatedAtDescIdDesc();
    }

    /*
     * =====================================================
     * CONSULTAR HISTORICO POR PRODUTO
     * =====================================================
     */

    @Transactional(readOnly = true)
    public List<HoneyStockAdjustment> listarPorProduto(
            Long productId) {

        if (productId == null) {

            throw new IllegalArgumentException(
                    "Product ID is required."
            );
        }

        return adjustmentRepository
                .findByProductIdOrderByCreatedAtDescIdDesc(
                        productId
                );
    }

    /*
     * =====================================================
     * EXECUTAR AJUSTE MANUAL
     * =====================================================
     *
     * Este e o metodo principal.
     *
     * A anotacao @Transactional garante
     * que a alteracao do saldo e o registro
     * historico participem da mesma transacao.
     *
     * Se ocorrer um erro, a transacao
     * sera revertida.
     */

    @Transactional
    public HoneyStockAdjustment ajustarEstoque(
            Long productId,
            LocalDate adjustmentDate,
            BigDecimal adjustmentQuantity,
            String reason) {

        /*
         * =============================================
         * 1. VALIDAR INFORMACOES
         * =============================================
         */

        if (productId == null) {

            throw new IllegalArgumentException(
                    "Product ID is required."
            );
        }

        if (adjustmentDate == null) {

            throw new IllegalArgumentException(
                    "Adjustment date is required."
            );
        }

        if (adjustmentDate.isAfter(LocalDate.now())) {

            throw new IllegalArgumentException(
                    "Adjustment date cannot be in the future."
            );
        }

        validarQuantidade(adjustmentQuantity);

        String normalizedReason =
                validarMotivo(reason);

        /*
         * =============================================
         * 2. BLOQUEAR PRODUTO
         * =============================================
         *
         * Impede que outra transacao altere
         * simultaneamente o mesmo registro.
         */

        Product product = productRepository
                .findByIdForUpdate(productId)
                .orElseThrow(() ->
                        new IllegalArgumentException(
                                "Honey product not found."
                        )
                );

        validarProdutoMel(product);

        /*
         * =============================================
         * 3. CONSULTAR SALDO ANTERIOR
         * =============================================
         */

        BigDecimal previousQuantity =
                product.getAvailableQuantity();

        if (previousQuantity == null) {

            throw new IllegalStateException(
                    "Honey balance is not configured."
            );
        }

        /*
         * =============================================
         * 4. CALCULAR NOVO SALDO
         * =============================================
         */

        BigDecimal newQuantity =
                previousQuantity.add(adjustmentQuantity);

        /*
         * Impede saldo negativo.
         */

        if (newQuantity.compareTo(BigDecimal.ZERO) < 0) {

            throw new IllegalArgumentException(
                    "Insufficient honey quantity."
            );
        }

        /*
         * Mantem duas casas decimais.
         */

        newQuantity = newQuantity.setScale(
                2,
                RoundingMode.UNNECESSARY
        );

        /*
         * =============================================
         * 5. ATUALIZAR PRODUCTS
         * =============================================
         */

        product.setAvailableQuantity(
                newQuantity
        );

        productRepository.save(product);

        /*
         * =============================================
         * 6. CRIAR HISTORICO
         * =============================================
         */

        HoneyStockAdjustment adjustment =
                new HoneyStockAdjustment(
                        product.getId(),
                        adjustmentDate,
                        previousQuantity,
                        adjustmentQuantity,
                        newQuantity,
                        normalizedReason
                );

        /*
         * =============================================
         * 7. SALVAR HISTORICO
         * =============================================
         *
         * Products e historico fazem parte
         * da mesma transacao.
         */

        return adjustmentRepository.save(adjustment);
    }
}