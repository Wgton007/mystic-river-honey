package com.mysticriverhoney.entity;

import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import jakarta.persistence.Id;
import jakarta.persistence.Column;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;

import lombok.Getter;
import lombok.Setter;
import lombok.NoArgsConstructor;
import lombok.AllArgsConstructor;

/*
 * =====================================================
 * CUSTOMER ENTITY
 * =====================================================
 *
 * Representa um cliente cadastrado no sistema.
 *
 * REGRAS:
 *
 * - Clientes ativos aparecem na lista principal.
 * - Clientes inativos permanecem no banco.
 * - Inativar nao significa excluir.
 * - Vendas antigas continuam associadas ao cliente.
 * - Clientes podem ser reativados.
 *
 * A coluna active foi criada inicialmente
 * no banco mystic_river_honey_test.
 */
@Entity
@Table(name = "Customer")

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor

public class Customer {

    /*
     * =====================================================
     * IDENTIFICADOR
     * =====================================================
     */
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /*
     * =====================================================
     * INFORMACOES PESSOAIS
     * =====================================================
     */

    @Column(name = "first_name")
    private String first_name;

    @Column(name = "last_name")
    private String last_name;

    @Column(name = "phone")
    private String phone;

    @Column(name = "email")
    private String email;

    /*
     * =====================================================
     * ENDERECO
     * =====================================================
     */

    @Column(name = "address")
    private String address;

    @Column(name = "city")
    private String city;

    @Column(name = "state")
    private String state;

    @Column(name = "zip_code")
    private String zip_code;

    /*
     * =====================================================
     * OBSERVACOES
     * =====================================================
     */

    @Column(name = "notes", columnDefinition = "TEXT")
    private String notes;

    /*
     * =====================================================
     * STATUS DO CLIENTE
     * =====================================================
     *
     * true  = Active
     * false = Inactive
     *
     * Clientes existentes receberam true
     * quando adicionamos a coluna no MySQL.
     *
     * Novos clientes tambem comecam ativos.
     *
     * Boolean permite trabalhar com
     * os metodos gerados pelo Lombok.
     */
    @Column(name = "active", nullable = false)
    private Boolean active = true;

}