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
 * INVENTORY ITEM
 * =====================================================
 *
 * Representa um material armazenado no estoque.
 *
 * Exemplos:
 * - Jarras
 * - Tampas
 * - Embalagens
 * - Outros materiais
 *
 * IMPORTANTE LEMBRAR: As quantidades de Light Honey e Dark Honey
 * sao controladas pela entidade Product.
 *
 * InventoryItem controla apenas materiais.
 */

@Entity
@Table(name = "`InventoryItem`")

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class InventoryItem {

    /*
     * Identificador unico do material.
     */
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /*
     * Nome do material.
     *
     * Exemplo: Glass Jar 16 oz.
     */
    @Column(nullable = false, length = 100)
    private String name;

    /*
     * Categoria do material.
     *
     * Exemplo: Packaging.
     */
    @Column(nullable = false, length = 50)
    private String category;

    /*
     * Quantidade disponivel no estoque.
     *
     * Pode aumentar com compras e diminuir
     * com o consumo de materiais.
     */
    @Column(precision = 10, scale = 2)
    private BigDecimal quantity;

    /*
     * Unidade utilizada.
     *
     * Exemplo: pcs.
     */
    @Column(nullable = false, length = 20)
    private String unit;

    /*
     * Observacoes adicionais sobre o material.
     */
    @Column(columnDefinition = "TEXT")
    private String notes;
}