package com.mysticriverhoney.repository;

import com.mysticriverhoney.entity.ProductPrice;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

/*
 * Repository responsavel por consultar
 * os precos cadastrados no MySQL.
 */
@Repository
public interface ProductPriceRepository
        extends JpaRepository<ProductPrice, Long> {

    /*
     * Busca o preco de um produto
     * para um determinado tipo de frasco.
     */
    Optional<ProductPrice> findByProductIdAndJarTypeId(
            Long productId,
            Long jarTypeId
    );
}