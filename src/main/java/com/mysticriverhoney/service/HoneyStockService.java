package com.mysticriverhoney.service;

import java.math.BigDecimal;
import java.math.RoundingMode;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.mysticriverhoney.entity.Product;
import com.mysticriverhoney.repository.ProductRepository;

/*
 * Service responsavel pelo controle
 * da quantidade disponivel de mel.
 *
 * Regras:
 *
 * - Light Honey e Dark Honey ficam em Products.
 * - Producao aumenta o saldo.
 * - Compra de mel aumenta o saldo.
 * - Venda diminui o saldo.
 * - Inventory nao controla mel.
 */
@Service
public class HoneyStockService {

    private final ProductRepository productRepository;

    /*
     * Injecao de dependencia.
     */
    public HoneyStockService(
            ProductRepository productRepository) {

        this.productRepository = productRepository;
    }

    /*
     * =====================================================
     * CONSULTAR SALDO
     * =====================================================
     */
    @Transactional(readOnly = true)
    public BigDecimal consultarSaldo(Long productId) {

        Product product = productRepository.findById(productId)
                .orElseThrow(() ->
                        new IllegalArgumentException(
                                "Honey product not found."
                        )
                );

        return product.getAvailableQuantity() == null
                ? BigDecimal.ZERO
                : product.getAvailableQuantity();
    }

    /*
     * =====================================================
     * ADICIONAR MEL
     * =====================================================
     *
     * Utilizado por:
     * - Production
     * - Honey Purchased em Expenses
     */
    @Transactional
    public void adicionarMel(
            Long productId,
            BigDecimal quantity) {

        validarQuantidade(quantity);

        movimentarSaldo(productId, quantity);
    }

    /*
     * =====================================================
     * DESCONTAR MEL
     * =====================================================
     *
     * Utilizado por Sales.
     */
    @Transactional
    public void descontarMel(
            Long productId,
            BigDecimal quantity) {

        validarQuantidade(quantity);

        movimentarSaldo(productId, quantity.negate());
    }

    /*
     * =====================================================
     * MOVIMENTAR SALDO
     * =====================================================
     *
     * Valores positivos aumentam.
     * Valores negativos diminuem.
     */
    private void movimentarSaldo(
            Long productId,
            BigDecimal movement) {

        /*
         * Bloqueia o produto durante
         * a atualizacao.
         */
        Product product = productRepository
                .findByIdForUpdate(productId)
                .orElseThrow(() ->
                        new IllegalArgumentException(
                                "Honey product not found."
                        )
                );

        /*
         * Garante que apenas os dois produtos
         * de mel sejam movimentados.
         */
        if (!productId.equals(1L) &&
                !productId.equals(2L)) {

            throw new IllegalArgumentException(
                    "Unsupported honey product."
            );
        }

        /*
         * Consulta o saldo atual.
         */
        BigDecimal currentBalance =
                product.getAvailableQuantity();

        if (currentBalance == null) {
            throw new IllegalStateException(
                    "Honey balance is not configured."
            );
        }

        /*
         * Calcula o novo saldo.
         */
        BigDecimal newBalance =
                currentBalance.add(movement);

        /*
         * Impede estoque negativo.
         */
        if (newBalance.compareTo(BigDecimal.ZERO) < 0) {
            throw new IllegalArgumentException(
                    "Insufficient honey quantity."
            );
        }

        /*
         * Salva o novo saldo.
         */
        product.setAvailableQuantity(
                newBalance.setScale(
                        2,
                        RoundingMode.HALF_UP
                )
        );

        productRepository.save(product);
    }

    /*
     * =====================================================
     * VALIDAR QUANTIDADE
     * =====================================================
     */
    private void validarQuantidade(BigDecimal quantity) {

        if (quantity == null ||
                quantity.compareTo(BigDecimal.ZERO) <= 0) {

            throw new IllegalArgumentException(
                    "Honey quantity must be greater than zero."
            );
        }

        if (quantity.stripTrailingZeros().scale() > 2) {

            throw new IllegalArgumentException(
                    "Honey quantity cannot exceed two decimal places."
            );
        }
    }
}