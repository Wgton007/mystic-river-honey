package com.mysticriverhoney.repository;

import java.util.List;
import java.util.Optional;

import jakarta.persistence.LockModeType;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import com.mysticriverhoney.entity.Labor;

/*
 * Repository responsavel pelos registros
 * de horas trabalhadas.
 *
 * Labor e independente de Expenses.
 */
@Repository
public interface LaborRepository
        extends JpaRepository<Labor, Long> {

    /*
     * Lista os registros de uma temporada,
     * ordenados pela data mais recente.
     */
    List<Labor> findBySeasonIdOrderByDateDescIdDesc(
            Long seasonId
    );

    /*
     * Busca um registro com bloqueio.
     *
     * Utilizado em Edit e Delete
     * dentro de uma transacao.
     */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT l FROM Labor l WHERE l.id = :id")
    Optional<Labor> findByIdForUpdate(
            @Param("id") Long id
    );
}