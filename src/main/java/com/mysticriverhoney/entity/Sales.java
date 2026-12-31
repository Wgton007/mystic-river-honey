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
 * =====================================================
 * SALES ENTITY
 * =====================================================
 *
 * Representa uma venda registrada no sistema.
 *
 * Cada venda pertence a uma temporada e a um cliente.
 *
 * Os produtos vendidos sao registrados separadamente
 * pela entidade SaleItem.
 *
 * Esta entidade armazena os dados gerais da venda.
 * As regras de negocio ficam no SalesService.
 */

@Entity
@Table(name = "`Sales`")

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class Sales {

    /*
     * Identificador unico da venda.
     */
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /*
     * Identificador da temporada da venda.
     */
    @Column(name = "season_id", nullable = false)
    private Long seasonId;

    /*
     * Identificador do cliente.
     */
    @Column(name = "customer_id", nullable = false)
    private Long customerId;

    /*
     * Data e horario da venda.
     */
    @Column(nullable = false)
    private LocalDateTime date;

    /*
     * Quantidade de jarras devolvidas pelo cliente.
     */
    @Column(name = "returned_jars")
    private Integer returnedJars;

    /*
     * Credito concedido pela devolucao de jarras.
     */
    @Column(
            name = "jars_credit",
            precision = 10,
            scale = 2
    )
    private BigDecimal jarsCredit;

    /*
     * Credito especial aplicado a venda.
     */
    @Column(
            name = "special_credit",
            precision = 10,
            scale = 2
    )
    private BigDecimal specialCredit;

    /*
     * Valor total registrado para a venda.
     */
    @Column(
            name = "total_sale",
            nullable = false,
            precision = 10,
            scale = 2
    )
    private BigDecimal totalSale;

    /*
     * Observacoes adicionais sobre a venda.
     */
    @Column(columnDefinition = "TEXT")
    private String notes;
}