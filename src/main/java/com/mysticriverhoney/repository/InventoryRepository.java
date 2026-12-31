package com.mysticriverhoney.repository;

import java.util.Optional;

import com.mysticriverhoney.entity.InventoryItem;

import jakarta.persistence.LockModeType;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

/*
 * Repository responsavel pelo Inventory.
 *
 * Inventory controla:
 * - Jarras
 * - Tampas
 * - Materiais
 *
 * Mel disponivel pertence a Products.
 */
@Repository
public interface InventoryRepository
        extends JpaRepository<InventoryItem, Long> {

    /*
     * Busca item pelo nome.
     *
     * Mantido para compatibilidade
     * com Sales e outras funcionalidades.
     */
    Optional<InventoryItem> findByName(String name);

    /*
     * Busca item pelo nome com bloqueio.
     *
     * Preservado porque Sales pode utilizar
     * este metodo.
     */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT i FROM InventoryItem i WHERE i.name = :name")
    Optional<InventoryItem> findByNameForUpdate(
            @Param("name") String name
    );

    /*
     * Busca item pelo ID com bloqueio.
     *
     * Utilizado para acrescentar quantidades
     * compradas por Expenses.
     *
     * Deve ser chamado dentro de uma transacao.
     */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT i FROM InventoryItem i WHERE i.id = :id")
    Optional<InventoryItem> findByIdForUpdate(
            @Param("id") Long id
    );
}