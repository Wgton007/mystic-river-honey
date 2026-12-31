package com.mysticriverhoney.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

import com.mysticriverhoney.entity.Production;

/*
 * Repository responsavel pelos registros
 * de producao do Mystic River Honey.
 */
public interface ProductionRepository
        extends JpaRepository<Production, Long> {

    /*
     * Busca somente as producoes
     * de uma temporada especifica.
     */
    List<Production> findBySeasonId(Long seasonId);

}