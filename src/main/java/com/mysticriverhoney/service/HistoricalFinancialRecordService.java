package com.mysticriverhoney.service;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.mysticriverhoney.entity.HistoricalFinancialRecord;
import com.mysticriverhoney.entity.Season;

import com.mysticriverhoney.repository.HistoricalFinancialRecordRepository;

/*
 * =====================================================
 * MYSTIC RIVER HONEY
 * HISTORICAL FINANCIAL RECORD SERVICE
 * =====================================================
 *
 * Responsavel por consultar e registrar
 * informacoes historicas do negocio.
 *
 * REGRAS:
 *
 * 1. Nao movimenta Products ou Inventory.
 *
 * 2. Nao altera Sales ou Expenses operacionais.
 *
 * 3. Aceita campos historicos incompletos.
 *
 * 4. Nao inventa datas, quantidades ou valores.
 *
 * 5. Confere a temporada antes de salvar.
 *
 * 6. Utiliza uma identificacao de origem
 *    para reduzir o risco de duplicidades.
 *
 * =====================================================
 */

@Service
public class HistoricalFinancialRecordService {

    /*
     * =====================================================
     * DEPENDENCIAS
     * =====================================================
     */

    private final HistoricalFinancialRecordRepository repository;

    private final SeasonService seasonService;

    /*
     * =====================================================
     * CONSTRUTOR
     * =====================================================
     */

    public HistoricalFinancialRecordService(
            HistoricalFinancialRecordRepository repository,
            SeasonService seasonService) {

        this.repository = repository;
        this.seasonService = seasonService;
    }

    /*
     * =====================================================
     * CONSULTAR POR TEMPORADA
     * =====================================================
     *
     * Retorna os registros historicos de uma temporada.
     */

    @Transactional(readOnly = true)
    public List<HistoricalFinancialRecord> listarPorTemporada(
            Long seasonId) {

        return repository.findBySeasonIdOrderByDateAscIdAsc(
                seasonId
        );
    }

    /*
     * =====================================================
     * CONSULTAR POR TEMPORADA E TIPO
     * =====================================================
     *
     * Exemplos:
     *
     * SALE
     * EXPENSE
     * PRODUCTION
     * HONEY_PURCHASE
     */

    @Transactional(readOnly = true)
    public List<HistoricalFinancialRecord> listarPorTipo(
            Long seasonId,
            String recordType) {

        return repository
                .findBySeasonIdAndRecordTypeOrderByDateAscIdAsc(
                        seasonId,
                        recordType
                );
    }

    /*
     * =====================================================
     * CONTAR REGISTROS
     * =====================================================
     */

    @Transactional(readOnly = true)
    public long contarPorTemporada(Long seasonId) {

        return repository.countBySeasonId(seasonId);
    }

    /*
     * =====================================================
     * SALVAR REGISTRO HISTORICO
     * =====================================================
     *
     * Este metodo sera utilizado posteriormente
     * pelo processo de importacao.
     *
     * Campos desconhecidos podem ficar null.
     *
     * Nao altera estoque.
     */

    @Transactional
    public HistoricalFinancialRecord salvarRegistro(
            Long seasonId,
            LocalDate date,
            String recordType,
            String description,
            BigDecimal quantity,
            BigDecimal unitPrice,
            BigDecimal totalAmount,
            String notes,
            String source) {

        /*
         * 1. Valida a temporada.
         */

        if (seasonId == null) {

            throw new IllegalArgumentException(
                    "Season ID is required."
            );
        }

        Season season = seasonService
                .getSeasonById(seasonId)
                .orElseThrow(() ->
                        new IllegalArgumentException(
                                "Season not found."
                        )
                );

        /*
         * 2. Valida o tipo de registro.
         */

        if (recordType == null ||
                recordType.trim().isEmpty()) {

            throw new IllegalArgumentException(
                    "Record type is required."
            );
        }

        String normalizedType =
                recordType.trim().toUpperCase();

        if (!normalizedType.equals("SALE") &&
                !normalizedType.equals("EXPENSE") &&
                !normalizedType.equals("PRODUCTION") &&
                !normalizedType.equals("HONEY_PURCHASE")) {

            throw new IllegalArgumentException(
                    "Invalid historical record type."
            );
        }

        /*
         * 3. Confere se a data pertence
         *    ao ano da temporada.
         *
         * Se a data for desconhecida,
         * ela permanece null.
         */

        if (date != null &&
                date.getYear() != season.getYear()) {

            throw new IllegalArgumentException(
                    "Record date does not match season year."
            );
        }

        /*
         * 4. Prepara o registro.
         */

        HistoricalFinancialRecord record =
                new HistoricalFinancialRecord();

        record.setSeasonId(seasonId);
        record.setDate(date);
        record.setRecordType(normalizedType);

        record.setDescription(
                description == null
                        ? null
                        : description.trim()
        );

        record.setQuantity(quantity);
        record.setUnitPrice(unitPrice);
        record.setTotalAmount(totalAmount);

        record.setNotes(notes);
        record.setSource(source);

        /*
         * 5. Salva no banco.
         *
         * IMPORTANTE:
         *
         * Este Service nao chama:
         *
         * - HoneyStockService
         * - InventoryService
         * - SalesService
         * - ExpensesService
         *
         * Portanto, nao movimenta estoque.
         */

        return repository.save(record);
    }
}