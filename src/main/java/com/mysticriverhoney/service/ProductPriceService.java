package com.mysticriverhoney.service;

import com.mysticriverhoney.entity.ProductPrice;
import com.mysticriverhoney.repository.ProductPriceRepository;

import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Optional;

/*
 * Service responsavel por consultar
 * os precos de venda dos produtos.
 */
@Service
public class ProductPriceService {

    private final ProductPriceRepository productPriceRepository;

    // Recebe o Repository pelo construtor.
    public ProductPriceService(
            ProductPriceRepository productPriceRepository) {

        this.productPriceRepository = productPriceRepository;
    }

    /*
     * Retorna todos os precos cadastrados.
     */
    public List<ProductPrice> getAllPrices() {
        return productPriceRepository.findAll();
    }

    /*
     * Busca o preco de um produto
     * para um determinado tipo de frasco.
     */
    public Optional<ProductPrice> getPrice(
            Long productId,
            Long jarTypeId) {

        return productPriceRepository
                .findByProductIdAndJarTypeId(
                        productId,
                        jarTypeId
                );
    }
}