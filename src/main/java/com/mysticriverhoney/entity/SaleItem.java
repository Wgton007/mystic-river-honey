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
 * Representa um item de uma venda.
 *
 * Uma venda pode possuir varios itens.
 * Cada item identifica:
 * - Produto vendido
 * - Tipo de frasco
 * - Quantidade
 * - Preco unitario
 * - Total do item
 */
@Entity
@Table(name = "SaleItem")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class SaleItem {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    // Identifica a venda a qual o item pertence.
    @Column(name = "sale_id", nullable = false)
    private Long saleId;

    // Identifica Light Honey ou Dark Honey.
    @Column(name = "product_id", nullable = false)
    private Long productId;

    // Identifica o modelo do frasco.
    @Column(name = "jar_type_id", nullable = false)
    private Long jarTypeId;

    // Quantidade vendida.
    @Column(nullable = false)
    private Integer quantity;

    // Preco praticado no momento da venda.
    @Column(name = "unit_price", precision = 10, scale = 2)
    private BigDecimal unitPrice;

    // Total deste item.
    @Column(name = "item_total", precision = 10, scale = 2)
    private BigDecimal itemTotal;

    // Observacoes opcionais.
    @Column(columnDefinition = "TEXT")
    private String notes;
}