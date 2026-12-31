package com.mysticriverhoney.service;

import com.mysticriverhoney.entity.Season;
import com.mysticriverhoney.repository.SeasonRepository;

import org.springframework.stereotype.Service;
import org.springframework.data.domain.Sort;

import java.util.List;
import java.util.Optional;

/*
 * Service responsavel pelas regras
 * de negocio das temporadas.
 *
 * Regras:
 *
 * - A temporada ativa e identificada
 *   pelo status "Active".
 *
 * - Temporadas historicas podem ser
 *   consultadas.
 *
 * - A selecao da temporada e controlada
 *   pelo Controller e pela sessao.
 *
 * - Labor nao utiliza valor fixo por hora.
 */
@Service
public class SeasonService {

    private final SeasonRepository seasonRepository;

    /*
     * Injecao do Repository.
     */
    public SeasonService(
            SeasonRepository seasonRepository) {

        this.seasonRepository = seasonRepository;
    }

    /*
     * =====================================================
     * LISTAR TEMPORADAS
     * =====================================================
     *
     * Ordena da mais recente para a mais antiga.
     */
    public List<Season> getAllSeasons() {

        return seasonRepository.findAll(
                Sort.by("year").descending()
        );
    }

    /*
     * =====================================================
     * OBTER TEMPORADA ATIVA
     * =====================================================
     */
    public Season getActiveSeason() {

        return seasonRepository
                .findByStatusIgnoreCase("Active")
                .orElseThrow(() ->
                        new IllegalStateException(
                                "No active season found."
                        )
                );
    }

    /*
     * =====================================================
     * BUSCAR TEMPORADA POR ID
     * =====================================================
     */
    public Optional<Season> getSeasonById(Long id) {

        return seasonRepository.findById(id);
    }
}