package com.mysticriverhoney.repository;

import com.mysticriverhoney.entity.SaleItem;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

/*
 * Repository responsavel pelo acesso
 * aos itens das vendas no MySQL.
 */
@Repository
public interface SaleItemRepository
        extends JpaRepository<SaleItem, Long> {

    /*
     * Busca todos os itens pertencentes
     * a uma venda especifica.
     */
    List<SaleItem> findBySaleId(Long saleId);
}