package com.mysticriverhoney.entity;

import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import jakarta.persistence.Id;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Column;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.JoinColumn;

import lombok.Getter;
import lombok.Setter;
import lombok.NoArgsConstructor;
import lombok.AllArgsConstructor;

import java.math.BigDecimal;

/*
 * Representa os precos dos produtos
 * conforme o tipo de frasco.
 */
@Entity
@Table(name = "ProductPrice")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class ProductPrice {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    // Produto: Light Honey ou Dark Honey.
    @ManyToOne
    @JoinColumn(name = "product_id")
    private Product product;

    // Tipo de frasco utilizado na venda.
    @ManyToOne
    @JoinColumn(name = "jar_type_id")
    private JarType jarType;

    // Preco de venda em dolares.
    @Column(name = "price")
    private BigDecimal price;

    // Observacoes opcionais.
    private String notes;
}