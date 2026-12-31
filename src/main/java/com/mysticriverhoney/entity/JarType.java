package com.mysticriverhoney.entity;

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
 * Representa os tipos de frascos utilizados
 * pela Mystic River Honey.
 *
 * A capacidade do frasco sera utilizada
 * para calcular o consumo de mel nas vendas.
 */
@Entity
@Table(name = "JarType")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class JarType {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    // Nome do modelo do frasco.
    private String name;

    // Capacidade do frasco em ounces (oz).
    @Column(name = "size_oz")
    private Double sizeOz;

    // Observacoes opcionais.
    private String notes;
}