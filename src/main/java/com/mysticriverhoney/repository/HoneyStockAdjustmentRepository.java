package com.mysticriverhoney.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import com.mysticriverhoney.entity.HoneyStockAdjustment;

/*
 * =====================================================
 * MYSTIC RIVER HONEY
 * HONEY STOCK ADJUSTMENT REPOSITORY
 * =====================================================
 *
 * Responsavel pelo acesso aos registros
 * de ajustes manuais de estoque de mel.
 *
 * REGRAS:
 *
 * - Os ajustes pertencem a Products.
 * - Nao representam despesas.
 * - Nao representam vendas.
 * - Nao representam producao.
 * - Nao movimentam Inventory.
 *
 * Este Repository apenas salva e consulta
 * o historico dos ajustes.
 *
 * A movimentacao do saldo sera realizada
 * pelo HoneyStockAdjustmentService.
 */

@Repository
public interface HoneyStockAdjustmentRepository
        extends JpaRepository<HoneyStockAdjustment, Long> {

    /*
     * =====================================================
     * HISTORICO COMPLETO
     * =====================================================
     *
     * Retorna todos os ajustes.
     *
     * Os registros mais recentes aparecem primeiro.
     */
    List<HoneyStockAdjustment>
            findAllByOrderByCreatedAtDescIdDesc();

    /*
     * =====================================================
     * HISTORICO POR PRODUTO
     * =====================================================
     *
     * Permite consultar somente os ajustes
     * de Light Honey ou Dark Honey.
     */
    List<HoneyStockAdjustment>
            findByProductIdOrderByCreatedAtDescIdDesc(
                    Long productId
            );
}