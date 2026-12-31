package com.mysticriverhoney.repository;

import java.util.List;
import java.util.Optional;

import jakarta.persistence.LockModeType;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.mysticriverhoney.entity.Expenses;

/*
 * Repository responsavel pelas despesas.
 *
 * Inclui busca com bloqueio para proteger
 * operacoes de Edit e Delete.
 */
public interface ExpensesRepository
        extends JpaRepository<Expenses, Long> {

    /*
     * Lista despesas da temporada,
     * ordenadas pelas mais recentes.
     */
    List<Expenses> findBySeasonIdOrderByDateDescIdDesc(
            Long seasonId
    );

    /*
     * Busca uma despesa pelo ID
     * e bloqueia o registro durante
     * a transacao.
     *
     * Utilizado em Edit e Delete.
     */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT e FROM Expenses e WHERE e.id = :id")
    Optional<Expenses> findByIdForUpdate(
            @Param("id") Long id
    );
}