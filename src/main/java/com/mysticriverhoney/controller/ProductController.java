package com.mysticriverhoney.controller;

import com.mysticriverhoney.service.ProductService;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

/*
 * =====================================================
 * PRODUCT CONTROLLER
 * =====================================================
 *
 * Responsavel pela pagina de produtos.
 *
 * O Controller recebe as requisicoes e utiliza
 * o ProductService para consultar os produtos.
 *
 * Nenhuma alteracao de estoque e realizada aqui.
 */

@Controller
public class ProductController {

    // Service responsavel pela consulta dos produtos.
    private final ProductService productService;

    /*
     * Construtor utilizado pelo Spring
     * para injetar o ProductService.
     */
    public ProductController(ProductService productService) {
        this.productService = productService;
    }

    /*
     * Exibe a lista de produtos cadastrados.
     *
     * URL: GET /products
     *
     * Envia os produtos para o template products.html.
     */
    @GetMapping("/products")
    public String showProducts(Model model) {

        model.addAttribute(
                "products",
                productService.getAllProducts()
        );

        return "products";
    }
}