package com.mysticriverhoney.service;

import com.mysticriverhoney.entity.Product;
import com.mysticriverhoney.repository.ProductRepository;
import org.springframework.stereotype.Service;

import java.util.List;

/*
 * Service responsável pelas regras de negócio dos produtos.
 */
@Service
public class ProductService {

    private final ProductRepository productRepository;

    public ProductService(ProductRepository productRepository) {
        this.productRepository = productRepository;
    }

    /*
     * Retorna todos os produtos cadastrados.
     */
    public List<Product> getAllProducts() {
        return productRepository.findAll();
    }
}