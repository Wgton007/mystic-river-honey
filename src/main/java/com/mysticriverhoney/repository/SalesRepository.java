package com.mysticriverhoney.repository;

import java.util.List;
import java.util.Optional;

import jakarta.persistence.LockModeType;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import com.mysticriverhoney.entity.Sales;

/*
 * Repository responsavel pelas vendas.
 */
@Repository
public interface SalesRepository
        extends JpaRepository<Sales, Long> {

    /*
     * Busca vendas de uma temporada.
     */
    List<Sales> findBySeasonId(Long seasonId);

    /*
     * Busca uma venda com bloqueio de escrita.
     *
     * Utilizado para impedir exclusoes
     * simultaneas da mesma venda.
     *
     * Deve ser chamado dentro de uma transacao.
     */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT s FROM Sales s WHERE s.id = :id")
    Optional<Sales> findByIdForUpdate(
            @Param("id") Long id
    );
}