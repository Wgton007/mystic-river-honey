package com.mysticriverhoney.entity;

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
 * Representa um fornecedor cadastrado
 * no Mystic River Honey.
 *
 * Os fornecedores serao registrados
 * automaticamente ao salvar uma despesa.
 *
 * O formulario podera sugerir nomes
 * utilizados anteriormente.
 */
@Entity
@Table(name = "`Supplier`")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class Supplier {

    // Identificador automatico do fornecedor.
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    // Nome obrigatorio do fornecedor.
    @Column(nullable = false, length = 100)
    private String name;

    // Informacoes opcionais.
    @Column(length = 45)
    private String phone;

    @Column(length = 100)
    private String email;

    @Column(columnDefinition = "TEXT")
    private String notes;
}