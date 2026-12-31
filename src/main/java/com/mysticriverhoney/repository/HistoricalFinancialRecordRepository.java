package com.mysticriverhoney.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import com.mysticriverhoney.entity.HistoricalFinancialRecord;

/*
 * =====================================================
 * MYSTIC RIVER HONEY
 * HISTORICAL FINANCIAL RECORD REPOSITORY
 * =====================================================
 *
 * Responsavel pela comunicacao entre o sistema
 * e a tabela HistoricalFinancialRecord.
 *
 * O Spring Data JPA fornece automaticamente
 * os metodos basicos:
 *
 * - save()
 * - findById()
 * - findAll()
 * - deleteById()
 *
 * REGRAS:
 *
 * 1. Este Repository nao movimenta estoque.
 *
 * 2. Nao modifica Sales ou Expenses.
 *
 * 3. Os registros sao utilizados para
 *    consultas e relatorios historicos.
 *
 * 4. O Service controlara a importacao
 *    e a prevencao de duplicidades.
 *
 * =====================================================
 */

@Repository
public interface HistoricalFinancialRecordRepository
        extends JpaRepository<HistoricalFinancialRecord, Long> {

    /*
     * =====================================================
     * BUSCAR POR TEMPORADA
     * =====================================================
     *
     * Exemplo:
     *
     * Retorna os registros associados
     * ao ID da temporada 2023.
     *
     * Importante:
     *
     * seasonId e o identificador do banco,
     * nao o ano diretamente.
     */

    List<HistoricalFinancialRecord>
            findBySeasonIdOrderByDateAscIdAsc(Long seasonId);

    /*
     * =====================================================
     * BUSCAR POR TEMPORADA E TIPO
     * =====================================================
     *
     * Exemplos de recordType:
     *
     * SALE
     * EXPENSE
     * PRODUCTION
     * HONEY_PURCHASE
     *
     * Permite que os Reports consultem
     * apenas os registros necessarios.
     */

    List<HistoricalFinancialRecord>
            findBySeasonIdAndRecordTypeOrderByDateAscIdAsc(
                    Long seasonId,
                    String recordType
            );

    /*
     * =====================================================
     * CONTAR REGISTROS POR TEMPORADA
     * =====================================================
     *
     * Util para conferir quantos registros
     * historicos foram importados.
     */

    long countBySeasonId(Long seasonId);
}
