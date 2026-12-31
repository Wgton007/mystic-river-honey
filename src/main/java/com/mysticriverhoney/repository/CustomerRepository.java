package com.mysticriverhoney.repository;

import java.util.List;

import com.mysticriverhoney.entity.Customer;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

/*
 * =====================================================
 * MYSTIC RIVER HONEY
 * CUSTOMER REPOSITORY
 * =====================================================
 *
 * Responsavel pelo acesso aos dados dos clientes.
 *
 * A consulta abaixo:
 *
 * - Busca somente clientes ativos.
 * - Ordena por sobrenome e nome.
 * - Nao modifica nenhum registro.
 */
@Repository
public interface CustomerRepository
        extends JpaRepository<Customer, Long> {

    /*
     * =====================================================
     * CLIENTES ATIVOS EM ORDEM ALFABETICA
     * =====================================================
     *
     * Utilizamos JPQL para ordenar pelos atributos
     * da entidade Customer.
     */
    @Query("""
            SELECT c
            FROM Customer c
            WHERE c.active = true
            ORDER BY c.last_name ASC, c.first_name ASC
            """)
    List<Customer> findActiveCustomersAlphabetically();

}