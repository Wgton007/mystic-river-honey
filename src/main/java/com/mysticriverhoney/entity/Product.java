package com.mysticriverhoney.entity;

import java.math.BigDecimal;

import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.Column;

import lombok.Getter;
import lombok.Setter;
import lombok.NoArgsConstructor;
import lombok.AllArgsConstructor;

/*
 * Representa um produto do Mystic River Honey.
 *
 * Atualmente trabalhamos com:
 * - Light Honey
 * - Dark Honey
 *
 * A quantidade disponivel de mel fica
 * armazenada em Products.
 *
 * Inventory sera utilizado para controlar
 * jarras, tampas e outros materiais.
 */
@Entity
@Table(name = "Product")

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class Product {

    /*
     * Identificador unico do produto.
     */
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /*
     * Nome do produto.
     */
    private String name;

    /*
     * Categoria do produto.
     */
    private String category;

    /*
     * Unidade utilizada.
     * Para mel, utilizamos lb.
     */
    private String unit;

    /*
     * Quantidade disponivel do produto.
     *
     * Aumenta com:
     * - Producao de mel.
     * - Compra de mel.
     *
     * Diminui com:
     * - Vendas.
     */
    @Column(
        name = "available_quantity",
        precision = 10,
        scale = 2
    )
    private BigDecimal availableQuantity;

    /*
     * Observacoes adicionais.
     */
    private String notes;
}