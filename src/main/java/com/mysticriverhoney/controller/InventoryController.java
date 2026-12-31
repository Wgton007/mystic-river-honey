package com.mysticriverhoney.controller;

import java.io.IOException;
import java.math.BigDecimal;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;

import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestParam;

import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import com.mysticriverhoney.entity.InventoryItem;
import com.mysticriverhoney.service.InventoryService;
import com.mysticriverhoney.service.InventoryPdfService;

/*
 * =====================================================
 * MYSTIC RIVER HONEY
 * INVENTORY CONTROLLER
 * =====================================================
 *
 * Responsavel pelas telas de Inventory.
 *
 * FUNCIONALIDADES:
 *
 * - Listar materiais.
 * - Cadastrar novos itens.
 * - Editar itens existentes.
 * - Imprimir lista de Inventory em PDF.
 *
 * IMPORTANTE:
 *
 * Honey continua sendo gerenciado em Products.
 *
 * A geracao do PDF e somente leitura.
 */
@Controller
public class InventoryController {

    /*
     * =====================================================
     * SERVICES
     * =====================================================
     */

    private final InventoryService inventoryService;
    private final InventoryPdfService inventoryPdfService;

    /*
     * =====================================================
     * CONSTRUCTOR
     * =====================================================
     */
    public InventoryController(
            InventoryService inventoryService,
            InventoryPdfService inventoryPdfService) {

        this.inventoryService = inventoryService;
        this.inventoryPdfService = inventoryPdfService;
    }

    /*
     * =====================================================
     * INVENTORY LIST
     * =====================================================
     *
     * GET /inventory
     */
    @GetMapping("/inventory")
    public String listarInventory(Model model) {

        model.addAttribute(
                "inventoryItems",
                inventoryService.listarTodos()
        );

        return "inventory";
    }

    /*
     * =====================================================
     * NEW INVENTORY ITEM
     * =====================================================
     *
     * GET /inventory/new
     */
    @GetMapping("/inventory/new")
    public String novoItem(Model model) {

        model.addAttribute(
                "inventoryItem",
                new InventoryItem()
        );

        model.addAttribute(
                "editMode",
                false
        );

        return "inventory-form";
    }

    /*
     * =====================================================
     * EDIT INVENTORY ITEM
     * =====================================================
     *
     * GET /inventory/edit/{id}
     */
    @GetMapping("/inventory/edit/{id}")
    public String editarItem(
            @PathVariable Long id,
            Model model,
            RedirectAttributes redirectAttributes) {

        try {

            InventoryItem item =
                    inventoryService.buscarPorId(id);

            /*
             * Impede editar registros antigos de Honey.
             */
            if ("Honey".equalsIgnoreCase(item.getCategory()) ||
                    "Light Honey".equalsIgnoreCase(item.getName()) ||
                    "Dark Honey".equalsIgnoreCase(item.getName())) {

                throw new IllegalArgumentException(
                        "Honey must be managed in Products."
                );
            }

            model.addAttribute(
                    "inventoryItem",
                    item
            );

            model.addAttribute(
                    "editMode",
                    true
            );

            return "inventory-form";

        } catch (IllegalArgumentException e) {

            redirectAttributes.addFlashAttribute(
                    "errorMessage",
                    e.getMessage()
            );

            return "redirect:/inventory";
        }
    }

    /*
     * =====================================================
     * SAVE NEW ITEM
     * =====================================================
     *
     * POST /inventory/save
     */
    @PostMapping("/inventory/save")
    public String salvarNovoItem(
            @RequestParam String name,
            @RequestParam String category,
            @RequestParam BigDecimal quantity,
            @RequestParam String unit,
            @RequestParam(required = false) String notes,
            RedirectAttributes redirectAttributes) {

        try {

            inventoryService.cadastrarItem(
                    name,
                    category,
                    quantity,
                    unit,
                    notes
            );

            redirectAttributes.addFlashAttribute(
                    "successMessage",
                    "Inventory Item created successfully."
            );

        } catch (IllegalArgumentException e) {

            redirectAttributes.addFlashAttribute(
                    "errorMessage",
                    e.getMessage()
            );

            return "redirect:/inventory/new";
        }

        return "redirect:/inventory";
    }

    /*
     * =====================================================
     * UPDATE EXISTING ITEM
     * =====================================================
     *
     * POST /inventory/update/{id}
     */
    @PostMapping("/inventory/update/{id}")
    public String atualizarItem(
            @PathVariable Long id,
            @RequestParam String category,
            @RequestParam BigDecimal quantity,
            @RequestParam(required = false) String notes,
            RedirectAttributes redirectAttributes) {

        try {

            inventoryService.atualizarItem(
                    id,
                    category,
                    quantity,
                    notes
            );

            redirectAttributes.addFlashAttribute(
                    "successMessage",
                    "Inventory Item updated successfully."
            );

        } catch (IllegalArgumentException e) {

            redirectAttributes.addFlashAttribute(
                    "errorMessage",
                    e.getMessage()
            );

            return "redirect:/inventory/edit/" + id;
        }

        return "redirect:/inventory";
    }

    /*
     * =====================================================
     * PRINT INVENTORY
     * =====================================================
     *
     * GET /inventory/print
     *
     * Gera um PDF contendo:
     *
     * - Logotipo Mystic River Honey.
     * - Lista de materiais.
     * - Categoria.
     * - Quantidade.
     * - Unidade.
     * - Data de emissao.
     * - Paginacao automatica.
     *
     * IMPORTANTE:
     *
     * Apenas consulta os dados.
     * Nao altera Inventory ou Products.
     */
    @GetMapping("/inventory/print")
    public ResponseEntity<byte[]> printInventory()
            throws IOException {

        /*
         * Solicita ao Service a geracao do PDF.
         */
        byte[] pdf =
                inventoryPdfService.generateInventoryPdf();

        /*
         * Exibe o PDF diretamente no navegador.
         */
        return ResponseEntity.ok()
                .header(
                        HttpHeaders.CONTENT_DISPOSITION,
                        "inline; filename=\"inventory-list.pdf\""
                )
                .contentType(MediaType.APPLICATION_PDF)
                .body(pdf);
    }
}