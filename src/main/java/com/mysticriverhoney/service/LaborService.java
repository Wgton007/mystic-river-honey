package com.mysticriverhoney.service;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.mysticriverhoney.entity.Labor;
import com.mysticriverhoney.entity.Season;
import com.mysticriverhoney.repository.LaborRepository;

/*
 * Service responsavel pelas horas trabalhadas.
 *
 * Labor nao representa despesa financeira.
 *
 * O objetivo e registrar o tempo dedicado
 * as atividades da Mystic River Honey.
 */
@Service
public class LaborService {

    private final LaborRepository laborRepository;
    private final SeasonService seasonService;

    /*
     * Injecao das dependencias.
     */
    public LaborService(
            LaborRepository laborRepository,
            SeasonService seasonService) {

        this.laborRepository = laborRepository;
        this.seasonService = seasonService;
    }

    /*
     * =====================================================
     * LISTAR LABOR POR TEMPORADA
     * =====================================================
     */
    @Transactional(readOnly = true)
    public List<Labor> listarPorTemporada(Long seasonId) {

        return laborRepository
                .findBySeasonIdOrderByDateDescIdDesc(seasonId);
    }

    /*
     * =====================================================
     * CALCULAR TOTAL DE HORAS
     * =====================================================
     *
     * Soma as horas de todas as atividades
     * registradas na temporada.
     */
    @Transactional(readOnly = true)
    public BigDecimal calcularTotalHoras(Long seasonId) {

        BigDecimal total = BigDecimal.ZERO;

        for (Labor labor : listarPorTemporada(seasonId)) {

            if (labor.getHours() != null) {

                total = total.add(labor.getHours());
            }
        }

        return total;
    }

    /*
     * =====================================================
     * BUSCAR LABOR POR ID
     * =====================================================
     */
    @Transactional(readOnly = true)
    public Labor buscarPorId(Long id) {

        if (id == null) {
            throw new IllegalArgumentException(
                    "Labor ID is required."
            );
        }

        Labor labor = laborRepository.findById(id)
                .orElseThrow(() ->
                        new IllegalArgumentException(
                                "Labor record not found."
                        )
                );

        validarTemporada(labor);

        return labor;
    }

    /*
     * =====================================================
     * CADASTRAR LABOR
     * =====================================================
     */
    @Transactional
    public Labor cadastrarLabor(
            LocalDate date,
            String activity,
            BigDecimal hours,
            String notes) {

        validarCampos(date, activity, hours);

        Season activeSeason = obterTemporadaAtiva();

        Labor labor = new Labor();

        labor.setSeasonId(activeSeason.getId());
        labor.setDate(date);
        labor.setActivity(activity.trim());
        labor.setHours(hours);
        labor.setNotes(notes);

        return laborRepository.save(labor);
    }

    /*
     * =====================================================
     * EDITAR LABOR
     * =====================================================
     */
    @Transactional
    public Labor editarLabor(
            Long id,
            LocalDate date,
            String activity,
            BigDecimal hours,
            String notes) {

        validarCampos(date, activity, hours);

        Labor labor = laborRepository
                .findByIdForUpdate(id)
                .orElseThrow(() ->
                        new IllegalArgumentException(
                                "Labor record not found."
                        )
                );

        validarTemporada(labor);

        labor.setDate(date);
        labor.setActivity(activity.trim());
        labor.setHours(hours);
        labor.setNotes(notes);

        return laborRepository.save(labor);
    }

    /*
     * =====================================================
     * EXCLUIR LABOR
     * =====================================================
     */
    @Transactional
    public void excluirLabor(Long id) {

        Labor labor = laborRepository
                .findByIdForUpdate(id)
                .orElseThrow(() ->
                        new IllegalArgumentException(
                                "Labor record not found."
                        )
                );

        validarTemporada(labor);

        laborRepository.delete(labor);
    }

    /*
     * =====================================================
     * VALIDAR CAMPOS
     * =====================================================
     */
    private void validarCampos(
            LocalDate date,
            String activity,
            BigDecimal hours) {

        if (date == null) {
            throw new IllegalArgumentException(
                    "Date is required."
            );
        }

        if (activity == null ||
                activity.trim().isEmpty() ||
                activity.trim().length() > 100) {

            throw new IllegalArgumentException(
                    "Invalid Labor Activity."
            );
        }

        if (hours == null ||
                hours.compareTo(BigDecimal.ZERO) <= 0 ||
                hours.stripTrailingZeros().scale() > 2) {

            throw new IllegalArgumentException(
                    "Invalid Labor Hours."
            );
        }
    }

    /*
     * =====================================================
     * OBTER TEMPORADA ATIVA
     * =====================================================
     */
    private Season obterTemporadaAtiva() {

        Season activeSeason = seasonService.getActiveSeason();

        if (activeSeason == null) {
            throw new IllegalStateException(
                    "No active season found."
            );
        }

        return activeSeason;
    }

    /*
     * =====================================================
     * VALIDAR TEMPORADA
     * =====================================================
     *
     * Impede editar ou excluir registros
     * de temporadas historicas.
     */
    private void validarTemporada(Labor labor) {

        Season activeSeason = obterTemporadaAtiva();

        if (!activeSeason.getId().equals(labor.getSeasonId())) {

            throw new IllegalArgumentException(
                    "Labor record does not belong to the active season."
            );
        }
    }
}