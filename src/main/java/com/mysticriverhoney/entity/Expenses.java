package com.mysticriverhoney.entity;

import java.math.BigDecimal;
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
import lombok.AllArgsConstructor;

/*
 * Representa uma despesa financeira do Mystic River Honey.
 *
 * Exemplos:
 * - Compra de mel
 * - Compra de jarras e tampas
 * - Compra de abelhas
 * - Outras despesas financeiras
 *
 * Labor e controlado separadamente.
 */
@Entity
@Table(name = "`Expenses`")

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor

public class Expenses {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "season_id", nullable = false)
    private Long seasonId;

    @Column(name = "supplier_id")
    private Long supplierId;

    @Column(nullable = false)
    private LocalDateTime date;

    @Column(nullable = false, length = 50)
    private String category;

    @Column(length = 255)
    private String description;

    @Column(name = "labor_category", length = 100)
    private String laborCategory;

    @Column(nullable = false, precision = 10, scale = 2)
    private BigDecimal quantity;

    @Column(nullable = false, length = 20)
    private String unit;

    @Column(nullable = false, precision = 10, scale = 2)
    private BigDecimal cost;

    @Column(name = "total_cost", nullable = false,
            precision = 10, scale = 2)
    private BigDecimal totalCost;

    @Column(columnDefinition = "TEXT")
    private String notes;

    @Column(name = "inventory_item_id")
    private Long inventoryItemId;

    /*
     * =====================================================
     * STOCK MOVEMENT CONTROL
     * =====================================================
     *
     * true:
     * A despesa movimentou estoque.
     *
     * false:
     * A despesa e somente financeira.
     *
     * Exemplos:
     *
     * Compra atual de mel:
     * true
     *
     * Compra historica de mel:
     * false
     *
     * Compra de abelhas:
     * false
     *
     * Esse campo evita movimentacoes indevidas
     * durante edicao ou exclusao.
     */
    @Column(name = "stock_movement_applied",
            nullable = false)
    private Boolean stockMovementApplied = false;
    /*
 * =====================================================
 * HISTORICAL RECORD CONTROL
 * =====================================================
 *
 * true:
 * Registro historico protegido.
 *
 * false:
 * Registro operacional normal.
 *
 * Registros historicos:
 * - Podem ser consultados.
 * - Participam dos relatorios.
 * - Nao podem ser editados.
 * - Nao podem ser excluidos.
 */
@Column(name = "historical_record", nullable = false)
private Boolean historicalRecord = false;

}