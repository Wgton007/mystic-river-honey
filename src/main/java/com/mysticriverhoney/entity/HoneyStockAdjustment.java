
package com.mysticriverhoney.entity;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import jakarta.persistence.Id;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Column;

import lombok.Getter;
import lombok.Setter;
import lombok.NoArgsConstructor;

/*
 * =====================================================
 * MYSTIC RIVER HONEY
 * HONEY STOCK ADJUSTMENT
 * =====================================================
 *
 * Registra o historico de ajustes manuais
 * realizados no estoque de mel.
 *
 * REGRAS:
 *
 * 1. Light Honey e Dark Honey ficam em Products.
 *
 * 2. Ajustes podem aumentar ou diminuir
 *    a quantidade disponivel de mel.
 *
 * 3. Todo ajuste precisa de um motivo.
 *
 * 4. O saldo anterior e posterior sao
 *    registrados para consulta.
 *
 * 5. Ajustes nao representam:
 *    - Sales
 *    - Expenses
 *    - Production
 *    - Inventory
 *
 * 6. Esta entidade registra o historico.
 *    A movimentacao sera realizada pelo Service.
 *
 * =====================================================
 */

@Entity
@Table(name = "HoneyStockAdjustment")

@Getter
@Setter
@NoArgsConstructor
public class HoneyStockAdjustment {

    /*
     * =====================================================
     * ID
     * =====================================================
     *
     * Identificador unico do ajuste.
     */
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /*
     * =====================================================
     * PRODUCT ID
     * =====================================================
     *
     * Identifica o produto de mel ajustado.
     *
     * Light Honey ou Dark Honey.
     *
     * Referencia o ID existente em Products.
     */
    @Column(
        name = "product_id",
        nullable = false
    )
    private Long productId;

    /*
     * =====================================================
     * ADJUSTMENT DATE
     * =====================================================
     *
     * Data informada por George
     * para o ajuste de estoque.
     */
    @Column(
        name = "adjustment_date",
        nullable = false
    )
    private LocalDate adjustmentDate;

    /*
     * =====================================================
     * PREVIOUS QUANTITY
     * =====================================================
     *
     * Quantidade disponivel antes do ajuste.
     *
     * Unidade: lb.
     */
    @Column(
        name = "previous_quantity",
        nullable = false,
        precision = 10,
        scale = 2
    )
    private BigDecimal previousQuantity;

    /*
     * =====================================================
     * ADJUSTMENT QUANTITY
     * =====================================================
     *
     * Diferenca aplicada ao estoque.
     *
     * Exemplos:
     *
     * +5.00 = adiciona 5 lb.
     * -3.00 = remove 3 lb.
     *
     * O Service validara o valor.
     */
    @Column(
        name = "adjustment_quantity",
        nullable = false,
        precision = 10,
        scale = 2
    )
    private BigDecimal adjustmentQuantity;

    /*
     * =====================================================
     * NEW QUANTITY
     * =====================================================
     *
     * Saldo final depois do ajuste.
     *
     * previousQuantity + adjustmentQuantity
     */
    @Column(
        name = "new_quantity",
        nullable = false,
        precision = 10,
        scale = 2
    )
    private BigDecimal newQuantity;

    /*
     * =====================================================
     * REASON
     * =====================================================
     *
     * Explicacao obrigatoria do ajuste.
     *
     * Exemplos:
     *
     * Inventory correction
     * Measurement correction
     * Honey loss
     * Initial stock correction
     */
    @Column(
        name = "reason",
        nullable = false,
        length = 500
    )
    private String reason;

    /*
     * =====================================================
     * CREATED AT
     * =====================================================
     *
     * Data e hora em que o ajuste
     * foi registrado no sistema.
     *
     * Diferente da adjustmentDate,
     * que representa a data informada.
     */
    @Column(
        name = "created_at",
        nullable = false
    )
    private LocalDateTime createdAt;

    /*
     * =====================================================
     * CONSTRUCTOR
     * =====================================================
     *
     * Utilizado pelo Service para criar
     * um novo registro de ajuste.
     */
    public HoneyStockAdjustment(
            Long productId,
            LocalDate adjustmentDate,
            BigDecimal previousQuantity,
            BigDecimal adjustmentQuantity,
            BigDecimal newQuantity,
            String reason) {

        this.productId = productId;
        this.adjustmentDate = adjustmentDate;
        this.previousQuantity = previousQuantity;
        this.adjustmentQuantity = adjustmentQuantity;
        this.newQuantity = newQuantity;
        this.reason = reason;

        /*
         * Registra automaticamente o momento
         * em que o ajuste foi criado.
         */
        this.createdAt = LocalDateTime.now();
    }
}