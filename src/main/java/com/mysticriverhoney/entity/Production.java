package com.mysticriverhoney.entity;

import java.math.BigDecimal;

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
 * PRODUCTION ENTITY
 * =====================================================
 *
 * Representa um registro de producao de mel.
 *
 * Cada registro pertence a uma temporada.
 *
 * O sistema permite:
 *
 * - Consultar producoes historicas.
 * - Registrar producao na temporada ativa.
 * - Consultar quantidades produzidas.
 * - Registrar observacoes.
 *
 * REGRAS:
 *
 * - A producao operacional aumenta o estoque
 *   de mel na entidade Product.
 *
 * - Registros historicos nao devem modificar
 *   o estoque atual.
 *
 * - Esta entidade apenas representa os dados.
 *   As regras de negocio ficam no ProductionService.
 */

@Entity
@Table(name = "`Production`")

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class Production {

    /*
     * Identificador unico do registro.
     */
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /*
     * Identificador da temporada.
     *
     * Relaciona a producao com Season.
     */
    @Column(name = "season_id", nullable = false)
    private Long seasonId;

    /*
     * Quantidade de Light Honey produzida.
     *
     * Unidade: libras (lb).
     */
    @Column(
            name = "light_honey_produced",
            nullable = false,
            precision = 10,
            scale = 2
    )
    private BigDecimal lightHoneyProduced;

    /*
     * Quantidade de Dark Honey produzida.
     *
     * Unidade: libras (lb).
     */
    @Column(
            name = "dark_honey_produced",
            nullable = false,
            precision = 10,
            scale = 2
    )
    private BigDecimal darkHoneyProduced;

    /*
     * Quantidade de mel comprado.
     *
     * Unidade: libras (lb).
     *
     * Mantido para preservar registros existentes
     * e a compatibilidade com os relatorios.
     */
    @Column(
            name = "honey_purchased",
            nullable = false,
            precision = 10,
            scale = 2
    )
    private BigDecimal honeyPurchased;

    /*
     * Observacoes sobre a producao.
     */
    @Column(columnDefinition = "TEXT")
    private String notes;
}