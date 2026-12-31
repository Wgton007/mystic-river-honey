package com.mysticriverhoney.controller;

import java.io.IOException;
import java.math.BigDecimal;
import java.time.LocalDate;

import jakarta.servlet.http.HttpSession;

import org.springframework.format.annotation.DateTimeFormat;

import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;

import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import com.mysticriverhoney.entity.Expenses;
import com.mysticriverhoney.entity.Season;

import com.mysticriverhoney.repository.SupplierRepository;

import com.mysticriverhoney.service.ExpensesPdfService;
import com.mysticriverhoney.service.ExpensesService;
import com.mysticriverhoney.service.InventoryService;
import com.mysticriverhoney.service.SeasonService;

/*
 * =====================================================
 * MYSTIC RIVER HONEY
 * EXPENSES CONTROLLER
 * =====================================================
 *
 * Responsavel pelas paginas e requisicoes
 * relacionadas as despesas.
 *
 * REGRAS:
 *
 * - 2024, 2025 e 2026 permitem manutencao.
 * - A temporada selecionada vem da sessao.
 * - O Service controla o estoque.
 * - Labor permanece separado.
 *
 * NOVA FUNCIONALIDADE:
 *
 * Compras de Inventory podem receber
 * Total Cost diretamente.
 *
 * O ExpensesService calcula Unit Cost
 * e preserva o total pago.
 *
 * =====================================================
 */

@Controller
public class ExpensesController {

    /*
     * =====================================================
     * DEPENDENCIAS
     * =====================================================
     */

    private final ExpensesService expensesService;
    private final SeasonService seasonService;
    private final SupplierRepository supplierRepository;
    private final InventoryService inventoryService;
    private final ExpensesPdfService expensesPdfService;

    /*
     * =====================================================
     * CONSTRUTOR
     * =====================================================
     */

    public ExpensesController(
            ExpensesService expensesService,
            SeasonService seasonService,
            SupplierRepository supplierRepository,
            InventoryService inventoryService,
            ExpensesPdfService expensesPdfService) {

        this.expensesService = expensesService;
        this.seasonService = seasonService;
        this.supplierRepository = supplierRepository;
        this.inventoryService = inventoryService;
        this.expensesPdfService = expensesPdfService;
    }

    /*
     * =====================================================
     * TEMPORADA SELECIONADA
     * =====================================================
     *
     * Recupera a temporada armazenada
     * na sessao do usuario.
     */

    private Season obterTemporadaSelecionada(
            HttpSession session) {

        Season activeSeason =
                seasonService.getActiveSeason();

        Long selectedSeasonId =
                (Long) session.getAttribute(
                        "selectedSeasonId"
                );

        Season selectedSeason;

        if (selectedSeasonId == null) {

            selectedSeason = activeSeason;

        } else {

            selectedSeason = seasonService
                    .getSeasonById(selectedSeasonId)
                    .orElse(activeSeason);
        }

        session.setAttribute(
                "selectedSeasonId",
                selectedSeason.getId()
        );

        return selectedSeason;
    }

    /*
     * =====================================================
     * VALIDAR PERMISSAO
     * =====================================================
     */

    private boolean temporadaPermiteDespesas(
            HttpSession session) {

        Season season =
                obterTemporadaSelecionada(session);

        return expensesService
                .temporadaPermiteDespesas(season);
    }

    private void validarTemporadaParaDespesas(
            HttpSession session) {

        if (!temporadaPermiteDespesas(session)) {

            throw new IllegalArgumentException(
                    "Expenses are not allowed for this season."
            );
        }
    }

    /*
     * =====================================================
     * EXPENSES LIST
     * =====================================================
     */

    @GetMapping("/expenses")
    public String listarExpenses(
            Model model,
            HttpSession session) {

        Season selectedSeason =
                obterTemporadaSelecionada(session);

        Season activeSeason =
                seasonService.getActiveSeason();

        model.addAttribute(
                "expenses",
                expensesService.listarPorTemporada(
                        selectedSeason.getId()
                )
        );

        model.addAttribute(
                "totalExpenses",
                expensesService.calcularTotalPorTemporada(
                        selectedSeason.getId()
                )
        );

        model.addAttribute(
                "selectedSeason",
                selectedSeason
        );

        model.addAttribute(
                "activeSeason",
                activeSeason
        );

        model.addAttribute(
                "canManageExpenses",
                expensesService.temporadaPermiteDespesas(
                        selectedSeason
                )
        );

        /*
         * Utilizado para consultar
         * nomes dos fornecedores.
         */
        model.addAttribute(
                "expensesService",
                expensesService
        );

        model.addAttribute(
                "suppliers",
                supplierRepository.findAll()
        );

        /*
         * Disponibiliza os materiais para
         * a lista Expenses.
         *
         * Isso ajudara a mostrar Inventory Item
         * no lugar da descricao.
         */
        model.addAttribute(
                "inventoryItems",
                inventoryService.listarTodos()
        );

        return "expenses";
    }

    /*
     * =====================================================
     * NEW PURCHASE
     * =====================================================
     */

    @GetMapping("/expenses/new")
    public String newExpense(
            Model model,
            HttpSession session) {

        if (!temporadaPermiteDespesas(session)) {

            return "redirect:/expenses";
        }

        model.addAttribute(
                "activeSeason",
                obterTemporadaSelecionada(session)
        );

        model.addAttribute(
                "suppliers",
                supplierRepository.findAll()
        );

        model.addAttribute(
                "inventoryItems",
                inventoryService.listarTodos()
        );

        return "expenses-form";
    }

    /*
     * =====================================================
     * EDIT EXPENSE
     * =====================================================
     */

    @GetMapping("/expenses/edit/{id}")
    public String editExpense(
            @PathVariable Long id,
            Model model,
            HttpSession session,
            RedirectAttributes redirectAttributes) {

        if (!temporadaPermiteDespesas(session)) {

            return "redirect:/expenses";
        }

        try {

            Expenses expense =
                    expensesService.buscarPorId(id);

            Season selected =
                    obterTemporadaSelecionada(session);

            if (!selected.getId().equals(
                    expense.getSeasonId())) {

                throw new IllegalArgumentException(
                        "Expense does not belong to selected season."
                );
            }

            model.addAttribute(
                    "expense",
                    expense
            );

            model.addAttribute(
                    "supplierName",
                    expensesService.buscarNomeFornecedor(
                            expense.getSupplierId()
                    )
            );

            model.addAttribute(
                    "suppliers",
                    supplierRepository.findAll()
            );

            return "expenses-edit";

        } catch (IllegalArgumentException e) {

            redirectAttributes.addFlashAttribute(
                    "errorMessage",
                    e.getMessage()
            );

            return "redirect:/expenses";
        }
    }

    /*
     * =====================================================
     * UPDATE EXPENSE
     * =====================================================
     */

    @PostMapping("/expenses/update/{id}")
    public String updateExpense(
            @PathVariable Long id,

            @RequestParam("date")
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
            LocalDate date,

            @RequestParam("description")
            String description,

            @RequestParam("quantity")
            BigDecimal quantity,

            @RequestParam("unitCost")
            BigDecimal unitCost,

            @RequestParam(
                    value = "supplier",
                    required = false
            )
            String supplierName,

            @RequestParam(
                    value = "notes",
                    required = false
            )
            String notes,

            HttpSession session,
            RedirectAttributes redirectAttributes) {

        if (!temporadaPermiteDespesas(session)) {

            return "redirect:/expenses";
        }

        try {

            Season selected =
                    obterTemporadaSelecionada(session);

            Expenses expense =
                    expensesService.buscarPorId(id);

            if (!selected.getId().equals(
                    expense.getSeasonId())) {

                throw new IllegalArgumentException(
                        "Expense does not belong to selected season."
                );
            }

            expensesService.editarDespesa(
                    id,
                    date,
                    description,
                    quantity,
                    unitCost,
                    supplierName,
                    notes
            );

            redirectAttributes.addFlashAttribute(
                    "successMessage",
                    "Expense updated successfully."
            );

        } catch (IllegalArgumentException e) {

            redirectAttributes.addFlashAttribute(
                    "errorMessage",
                    e.getMessage()
            );
        }

        return "redirect:/expenses";
    }

    /*
     * =====================================================
     * DELETE EXPENSE
     * =====================================================
     */

    @PostMapping("/expenses/delete/{id}")
    public String deleteExpense(
            @PathVariable Long id,
            HttpSession session,
            RedirectAttributes redirectAttributes) {

        if (!temporadaPermiteDespesas(session)) {

            return "redirect:/expenses";
        }

        try {

            Season selected =
                    obterTemporadaSelecionada(session);

            Expenses expense =
                    expensesService.buscarPorId(id);

            if (!selected.getId().equals(
                    expense.getSeasonId())) {

                throw new IllegalArgumentException(
                        "Expense does not belong to selected season."
                );
            }

            expensesService.excluirDespesa(id);

            redirectAttributes.addFlashAttribute(
                    "successMessage",
                    "Expense deleted successfully."
            );

        } catch (IllegalArgumentException e) {

            redirectAttributes.addFlashAttribute(
                    "errorMessage",
                    e.getMessage()
            );
        }

        return "redirect:/expenses";
    }

    /*
     * =====================================================
     * SAVE HONEY PURCHASED
     * =====================================================
     */

    @PostMapping("/expenses/save-honey")
    public String saveHoneyPurchased(
            @RequestParam("date")
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
            LocalDate date,

            @RequestParam("productId")
            Long productId,

            @RequestParam("quantity")
            BigDecimal quantity,

            @RequestParam("unitCost")
            BigDecimal unitCost,

            @RequestParam(
                    value = "supplier",
                    required = false
            )
            String supplierName,

            @RequestParam(
                    value = "notes",
                    required = false
            )
            String notes,

            HttpSession session) {

        validarTemporadaParaDespesas(session);

        Season selected =
                obterTemporadaSelecionada(session);

        expensesService.salvarCompraMel(
                selected.getId(),
                date,
                productId,
                quantity,
                unitCost,
                supplierName,
                notes
        );

        return "redirect:/expenses";
    }

    /*
     * =====================================================
     * SAVE GENERAL EXPENSE
     * =====================================================
     */

    @PostMapping("/expenses/save-general")
    public String saveGeneralExpense(
            @RequestParam("date")
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
            LocalDate date,

            @RequestParam("category")
            String category,

            @RequestParam("description")
            String description,

            @RequestParam("quantity")
            BigDecimal quantity,

            @RequestParam("unit")
            String unit,

            @RequestParam("unitCost")
            BigDecimal unitCost,

            @RequestParam(
                    value = "supplier",
                    required = false
            )
            String supplierName,

            @RequestParam(
                    value = "notes",
                    required = false
            )
            String notes,

            HttpSession session) {

        validarTemporadaParaDespesas(session);

        Season selected =
                obterTemporadaSelecionada(session);

        expensesService.salvarDespesaGeral(
                selected.getId(),
                date,
                category,
                description,
                quantity,
                unit,
                unitCost,
                supplierName,
                notes
        );

        return "redirect:/expenses";
    }

    /*
     * =====================================================
     * SAVE INVENTORY PURCHASE
     * =====================================================
     *
     * Recebe:
     *
     * - Quantity
     * - Total Cost
     * - Unit Cost calculado
     *
     * O Service preserva o valor total pago.
     */

    @PostMapping("/expenses/save-inventory")
    public String saveInventoryPurchase(
            @RequestParam("date")
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
            LocalDate date,

            @RequestParam("category")
            String category,

            @RequestParam("description")
            String description,

            @RequestParam(
                    value = "inventoryItemId",
                    required = false
            )
            Long inventoryItemId,

            @RequestParam("quantity")
            BigDecimal quantity,

            @RequestParam("unit")
            String unit,

            @RequestParam(
                    value = "unitCost",
                    required = false
            )
            BigDecimal unitCost,

            @RequestParam(
                    value = "totalCost",
                    required = false
            )
            BigDecimal totalCost,

            @RequestParam(
                    value = "supplier",
                    required = false
            )
            String supplierName,

            @RequestParam(
                    value = "notes",
                    required = false
            )
            String notes,

            HttpSession session) {

        validarTemporadaParaDespesas(session);

        Season selected =
                obterTemporadaSelecionada(session);

        /*
         * Utiliza o novo metodo do Service.
         *
         * O valor total informado sera preservado.
         */
        expensesService.salvarCompraInventoryComTotal(
                selected.getId(),
                date,
                category,
                description,
                inventoryItemId,
                quantity,
                unit,
                unitCost,
                totalCost,
                supplierName,
                notes
        );

        return "redirect:/expenses";
    }

    /*
     * =====================================================
     * EXPENSES REPORT PDF
     * =====================================================
     */

    @GetMapping("/expenses/pdf")
    public ResponseEntity<byte[]> gerarExpensesPdf(
            HttpSession session) throws IOException {

        Season selectedSeason =
                obterTemporadaSelecionada(session);

        byte[] pdf =
                expensesPdfService.gerarRelatorio(
                        selectedSeason.getId()
                );

        String fileName =
                "MysticRiverHoney_Expenses_"
                + selectedSeason.getYear()
                + ".pdf";

        HttpHeaders headers = new HttpHeaders();

        headers.setContentType(
                MediaType.APPLICATION_PDF
        );

        headers.set(
                HttpHeaders.CONTENT_DISPOSITION,
                "inline; filename=\"" + fileName + "\""
        );

        return new ResponseEntity<>(
                pdf,
                headers,
                HttpStatus.OK
        );
    }
}