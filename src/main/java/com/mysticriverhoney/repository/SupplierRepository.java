package com.mysticriverhoney.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import com.mysticriverhoney.entity.Supplier;

/*
 * Repository responsavel pelo acesso
 * aos fornecedores do Mystic River Honey.
 *
 * Permite:
 * - Consultar fornecedores existentes.
 * - Buscar fornecedores pelo nome.
 * - Mostrar sugestoes no formulario.
 * - Salvar novos fornecedores.
 */
@Repository
public interface SupplierRepository
        extends JpaRepository<Supplier, Long> {

    /*
     * Procura um fornecedor pelo nome,
     * ignorando maiusculas e minusculas.
     *
     * Exemplos:
     * Amazon
     * amazon
     * AMAZON
     *
     * Todos podem localizar o mesmo cadastro.
     */
    Optional<Supplier> findByNameIgnoreCase(String name);

    /*
     * Busca fornecedores que contenham
     * parte do nome digitado.
     *
     * Exemplo:
     * "Ama" pode encontrar "Amazon".
     */
    List<Supplier> findByNameContainingIgnoreCase(String name);
}