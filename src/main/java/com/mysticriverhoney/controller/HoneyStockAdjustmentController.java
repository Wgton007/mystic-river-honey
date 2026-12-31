package com.mysticriverhoney.controller;

import java.math.BigDecimal;
import java.time.LocalDate;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

import org.springframework.format.annotation.DateTimeFormat;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;

import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import com.mysticriverhoney.entity.Product;

import com.mysticriverhoney.service.ProductService;
import com.mysticriverhoney.service.HoneyStockAdjustmentService;

/*
 * =====================================================
 * MYSTIC RIVER HONEY
 * HONEY STOCK ADJUSTMENT CONTROLLER
 * =====================================================
 *
 * Responsavel pelas paginas e operacoes
 * de ajustes manuais de estoque de mel.
 *
 * REGRAS:
 *
 * - Light Honey e Dark Honey ficam em Products.
 * - Ajustes podem adicionar ou retirar mel.
 * - Todo ajuste exige um motivo.
 * - O saldo nao pode ficar negativo.
 * - O historico fica registrado.
 * - Nao cria Sales, Expenses ou Production.
 * - Nao movimenta Inventory.
 *
 * O Controller tambem fornece os nomes
 * reais dos produtos para o historico.
 *
 * A movimentacao definitiva e realizada
 * pelo HoneyStockAdjustmentService.
 */

@Controller
public class HoneyStockAdjustmentController {

    /*
     * =====================================================
     * SERVICES
     * =====================================================
     */

    private final ProductService productService;

    private final HoneyStockAdjustmentService
            adjustmentService;

    /*
     * =====================================================
     * CONSTRUCTOR
     * =====================================================
     */

    public HoneyStockAdjustmentController(
            ProductService productService,
            HoneyStockAdjustmentService adjustmentService) {

        this.productService = productService;
        this.adjustmentService = adjustmentService;
    }

    /*
     * =====================================================
     * ADJUST HONEY STOCK PAGE
     * =====================================================
     *
     * GET /products/honey-adjustment
     *
     * Abre o formulario e apresenta
     * os produtos e o historico.
     */

    @GetMapping("/products/honey-adjustment")
    public String showAdjustmentPage(Model model) {

        /*
         * =============================================
         * 1. CONSULTAR PRODUTOS
         * =============================================
         *
         * Consulta uma unica vez os produtos.
         */

        List<Product> products =
                productService.getAllProducts();

        model.addAttribute(
                "products",
                products
        );

        /*
         * =============================================
         * 2. MAPA DE NOMES DOS PRODUTOS
         * =============================================
         *
         * Relaciona:
         *
         * Product ID -> Product Name
         *
         * Exemplo:
         *
         * 1 -> Light Honey
         * 2 -> Dark Honey
         *
         * Os IDs acima sao apenas exemplos.
         *
         * Os nomes reais sao obtidos
         * diretamente do banco de dados.
         */

        Map<Long, String> productNames =
                products.stream()
                        .collect(
                                Collectors.toMap(
                                        Product::getId,
                                        Product::getName
                                )
                        );

        model.addAttribute(
                "productNames",
                productNames
        );

        /*
         * =============================================
         * 3. HISTORICO DOS AJUSTES
         * =============================================
         */

        model.addAttribute(
                "adjustments",
                adjustmentService.listarHistorico()
        );

        /*
         * =============================================
         * 4. DATA ATUAL
         * =============================================
         */

        model.addAttribute(
                "today",
                LocalDate.now()
        );

        return "honey-stock-adjustment";
    }

    /*
     * =====================================================
     * SAVE HONEY STOCK ADJUSTMENT
     * =====================================================
     *
     * POST /products/honey-adjustment
     *
     * Recebe os dados do formulario
     * e solicita a movimentacao ao Service.
     */

    @PostMapping("/products/honey-adjustment")
    public String saveAdjustment(
            @RequestParam("productId")
            Long productId,

            @RequestParam("adjustmentDate")
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
            LocalDate adjustmentDate,

            @RequestParam("adjustmentQuantity")
            BigDecimal adjustmentQuantity,

            @RequestParam("reason")
            String reason,

            RedirectAttributes redirectAttributes) {

        try {

            /*
             * Executa o ajuste.
             *
             * O Service:
             * - Valida o produto.
             * - Bloqueia o registro.
             * - Calcula o novo saldo.
             * - Impede saldo negativo.
             * - Salva Products.
             * - Registra o historico.
             */

            adjustmentService.ajustarEstoque(
                    productId,
                    adjustmentDate,
                    adjustmentQuantity,
                    reason
            );

            /*
             * Mensagem de sucesso.
             */

            redirectAttributes.addFlashAttribute(
                    "successMessage",
                    "Honey stock adjusted successfully."
            );

        } catch (IllegalArgumentException |
                 IllegalStateException e) {

            /*
             * Mensagem de erro.
             */

            redirectAttributes.addFlashAttribute(
                    "errorMessage",
                    e.getMessage()
            );
        }

        return "redirect:/products/honey-adjustment";
    }
}