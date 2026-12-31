package com.mysticriverhoney.controller;

import java.io.IOException;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import jakarta.servlet.http.HttpSession;

import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.ResponseBody;

import com.mysticriverhoney.dto.SaleRequest;

import com.mysticriverhoney.entity.Customer;
import com.mysticriverhoney.entity.SaleItem;
import com.mysticriverhoney.entity.Sales;
import com.mysticriverhoney.entity.Season;

import com.mysticriverhoney.repository.JarTypeRepository;
import com.mysticriverhoney.repository.ProductRepository;

import com.mysticriverhoney.service.CustomerService;
import com.mysticriverhoney.service.ProductPriceService;
import com.mysticriverhoney.service.ReceiptPdfService;
import com.mysticriverhoney.service.SalesReportPdfService;
import com.mysticriverhoney.service.SalesService;
import com.mysticriverhoney.service.SeasonService;

/*
 * =====================================================
 * MYSTIC RIVER HONEY MANAGEMENT SYSTEM
 * SALES CONTROLLER
 * =====================================================
 *
 * REGRAS:
 *
 * 2026:
 * - Criar, editar e excluir vendas.
 * - Movimentar estoque normalmente.
 *
 * 2024 E 2025:
 * - Criar vendas manualmente.
 * - Corrigir vendas existentes.
 * - Preservar precos historicos.
 * - Nao movimentar estoque atual.
 *
 * 2023 E ANTERIORES:
 * - Somente consulta historica.
 *
 * CLIENTES:
 * - Somente clientes ativos aparecem
 *   no formulario de novas vendas.
 *
 * IMPORTANTE:
 *
 * As regras definitivas de movimentacao
 * de estoque permanecem no SalesService.
 *
 * Este Controller nao modifica diretamente
 * Products, Inventory ou ProductPrice.
 */

@Controller
public class SalesController {

    /*
     * =====================================================
     * SERVICES
     * =====================================================
     */

    private final SalesService salesService;
    private final SeasonService seasonService;
    private final CustomerService customerService;
    private final ProductPriceService productPriceService;

    private final JarTypeRepository jarTypeRepository;
    private final ProductRepository productRepository;

    private final ReceiptPdfService receiptPdfService;
    private final SalesReportPdfService salesReportPdfService;

    /*
     * =====================================================
     * CONSTRUTOR
     * =====================================================
     */

    public SalesController(
            SalesService salesService,
            SeasonService seasonService,
            CustomerService customerService,
            ProductPriceService productPriceService,
            JarTypeRepository jarTypeRepository,
            ProductRepository productRepository,
            ReceiptPdfService receiptPdfService,
            SalesReportPdfService salesReportPdfService) {

        this.salesService = salesService;
        this.seasonService = seasonService;
        this.customerService = customerService;
        this.productPriceService = productPriceService;
        this.jarTypeRepository = jarTypeRepository;
        this.productRepository = productRepository;
        this.receiptPdfService = receiptPdfService;
        this.salesReportPdfService = salesReportPdfService;
    }

    /*
     * =====================================================
     * TEMPORADA SELECIONADA
     * =====================================================
     *
     * Recupera a temporada escolhida por George.
     *
     * Caso nenhuma esteja selecionada,
     * utiliza a temporada ativa.
     */

    private Season obterTemporada(HttpSession session) {

        Season activeSeason =
                seasonService.getActiveSeason();

        Long selectedSeasonId =
                (Long) session.getAttribute(
                        "selectedSeasonId"
                );

        if (selectedSeasonId == null) {

            session.setAttribute(
                    "selectedSeasonId",
                    activeSeason.getId()
            );

            return activeSeason;
        }

        Season selectedSeason =
                seasonService
                        .getSeasonById(selectedSeasonId)
                        .orElse(activeSeason);

        /*
         * Somente 2024, 2025 e 2026
         * podem ser selecionadas.
         */
        if (selectedSeason.getYear() < 2024 ||
                selectedSeason.getYear() > 2026) {

            selectedSeason = activeSeason;
        }

        session.setAttribute(
                "selectedSeasonId",
                selectedSeason.getId()
        );

        return selectedSeason;
    }

    /*
     * =====================================================
     * TEMPORADA ATIVA
     * =====================================================
     *
     * Identifica se a temporada selecionada
     * e a temporada ativa.
     *
     * Atualmente: 2026.
     */

    private boolean temporadaAtiva(Season season) {

        if (season == null) {
            return false;
        }

        Season activeSeason =
                seasonService.getActiveSeason();

        return activeSeason != null
                && activeSeason.getId().equals(
                        season.getId()
                );
    }

    /*
     * =====================================================
     * TEMPORADA EDITAVEL
     * =====================================================
     */

    private boolean temporadaEditavel(Season season) {

        if (season == null) {
            return false;
        }

        int year = season.getYear();

        return year >= 2024 && year <= 2026;
    }

    /*
     * =====================================================
     * TEMPORADA HISTORICA EDITAVEL
     * =====================================================
     *
     * 2024 e 2025:
     *
     * Permitem cadastros e correcoes
     * sem movimentar estoque atual.
     */

    private boolean temporadaHistoricaEditavel(Season season) {

        return temporadaEditavel(season)
                && !temporadaAtiva(season);
    }

    /*
     * =====================================================
     * BUSCAR TEMPORADA DA VENDA
     * =====================================================
     */

    private Season obterTemporadaDaVenda(Sales venda) {

        return seasonService
                .getSeasonById(venda.getSeasonId())
                .orElseThrow(() ->
                        new IllegalArgumentException(
                                "Sale season not found."
                        )
                );
    }

    /*
     * =====================================================
     * CLIENTES ATIVOS
     * =====================================================
     *
     * Clientes inativos nao aparecem
     * na lista de novas vendas.
     *
     * Os registros permanecem no banco.
     */

    private List<Customer> buscarClientesAtivos() {

        List<Customer> ativos =
                new ArrayList<>();

        for (Customer customer :
                customerService.getAllCustomers()) {

            /*
             * O campo active utiliza Boolean.
             *
             * Boolean.TRUE.equals evita erro
             * quando o valor estiver null.
             */
            if (Boolean.TRUE.equals(
                    customer.getActive()
            )) {

                ativos.add(customer);
            }
        }

        return ativos;
    }

    /*
     * =====================================================
     * PREPARAR FORMULARIO
     * =====================================================
     */

    private void prepararFormulario(Model model) {

        model.addAttribute(
                "customers",
                buscarClientesAtivos()
        );

        model.addAttribute(
                "jarTypes",
                jarTypeRepository.findAll()
        );

        model.addAttribute(
                "productPrices",
                productPriceService.getAllPrices()
        );

        /*
         * Nomes utilizados pelo JavaScript
         * para apresentar itens existentes.
         */
        model.addAttribute(
                "products",
                productRepository.findAll()
        );
    }

    /*
     * =====================================================
     * SALES LIST
     * =====================================================
     */

    @GetMapping("/sales")
    public String listarSales(
            Model model,
            HttpSession session) {

        Season selectedSeason =
                obterTemporada(session);

        Season activeSeason =
                seasonService.getActiveSeason();

        List<Sales> vendas = new ArrayList<>(
                salesService.listarPorTemporada(
                        selectedSeason.getId()
                )
        );

        /*
         * Ordena vendas mais recentes primeiro.
         */
        vendas.sort(
                Comparator.comparing(
                        Sales::getDate,
                        Comparator.nullsLast(
                                Comparator.reverseOrder()
                        )
                ).thenComparing(
                        Sales::getId,
                        Comparator.nullsLast(
                                Comparator.reverseOrder()
                        )
                )
        );

        /*
         * Mapa com os nomes dos clientes.
         *
         * Inclui ativos e inativos para
         * preservar a visualizacao historica.
         */
        Map<Long, String> customerNames =
                new HashMap<>();

        for (Customer customer :
                customerService.getAllCustomers()) {

            String firstName =
                    customer.getFirst_name() == null
                            ? ""
                            : customer.getFirst_name();

            String lastName =
                    customer.getLast_name() == null
                            ? ""
                            : customer.getLast_name();

            customerNames.put(
                    customer.getId(),
                    (firstName + " " + lastName).trim()
            );
        }

        /*
         * Nomes dos produtos.
         */
        Map<Long, String> productNames =
                new HashMap<>();

        productRepository.findAll().forEach(
                product -> productNames.put(
                        product.getId(),
                        product.getName()
                )
        );

        /*
         * Nomes das jarras.
         */
        Map<Long, String> jarNames =
                new HashMap<>();

        jarTypeRepository.findAll().forEach(
                jar -> jarNames.put(
                        jar.getId(),
                        jar.getName()
                )
        );

        /*
         * Itens de cada venda.
         */
        Map<Long, List<SaleItem>> saleItems =
                new HashMap<>();

        for (Sales venda : vendas) {

            saleItems.put(
                    venda.getId(),
                    salesService.listarItensDaVenda(
                            venda.getId()
                    )
            );
        }

        model.addAttribute("sales", vendas);
        model.addAttribute("saleItems", saleItems);

        model.addAttribute(
                "customerNames",
                customerNames
        );

        model.addAttribute(
                "productNames",
                productNames
        );

        model.addAttribute(
                "jarNames",
                jarNames
        );

        model.addAttribute(
                "selectedSeason",
                selectedSeason
        );

        model.addAttribute(
                "activeSeason",
                activeSeason
        );

        /*
         * Permite criar vendas em 2024,
         * 2025 e 2026.
         */
        model.addAttribute(
                "canCreateSale",
                temporadaEditavel(selectedSeason)
        );

        return "sales";
    }

    /*
     * =====================================================
     * NEW SALE
     * =====================================================
     */

    @GetMapping("/sales/new")
    public String novaVenda(
            Model model,
            HttpSession session) {

        Season selectedSeason =
                obterTemporada(session);

        if (!temporadaEditavel(selectedSeason)) {

            return "redirect:/sales";
        }

        prepararFormulario(model);

        model.addAttribute(
                "editMode",
                false
        );

        model.addAttribute(
                "historicalCorrection",
                false
        );

        /*
         * Indica ao formulario se a venda
         * pertence a uma temporada historica.
         */
        model.addAttribute(
                "historicalSeason",
                temporadaHistoricaEditavel(
                        selectedSeason
                )
        );

        model.addAttribute(
                "selectedSeason",
                selectedSeason
        );

        return "sales-form";
    }

    /*
     * =====================================================
     * SAVE SALE
     * =====================================================
     */

    @PostMapping("/sales/save")
    @ResponseBody
    public ResponseEntity<?> salvarVenda(
            @RequestBody SaleRequest request,
            HttpSession session) {

        try {

            Season selectedSeason =
                    obterTemporada(session);

            if (!temporadaEditavel(selectedSeason)) {

                throw new IllegalArgumentException(
                        "Sales are not allowed "
                        + "in this season."
                );
            }

            Sales venda =
                    salesService.salvarVenda(
                            request,
                            selectedSeason.getId()
                    );

            return ResponseEntity.ok(
                    Map.of(
                            "success", true,
                            "saleId", venda.getId()
                    )
            );

        } catch (IllegalArgumentException |
                 IllegalStateException e) {

            return ResponseEntity.badRequest().body(
                    Map.of(
                            "success", false,
                            "message", e.getMessage()
                    )
            );
        }
    }

    /*
     * =====================================================
     * CHECK STOCK
     * =====================================================
     *
     * Somente a temporada ativa consulta
     * disponibilidade de estoque.
     */

    @PostMapping("/sales/check-stock")
    @ResponseBody
    public ResponseEntity<?> verificarEstoque(
            @RequestBody SaleRequest request,
            HttpSession session) {

        try {

            Season selectedSeason =
                    obterTemporada(session);

            /*
             * Vendas historicas nao movimentam
             * nem consultam o estoque atual.
             */
            if (!temporadaAtiva(selectedSeason)) {

                return ResponseEntity.ok(
                        Map.of("success", true)
                );
            }

            salesService.verificarDisponibilidade(
                    request
            );

            return ResponseEntity.ok(
                    Map.of("success", true)
            );

        } catch (IllegalArgumentException |
                 IllegalStateException e) {

            return ResponseEntity.badRequest().body(
                    Map.of(
                            "success", false,
                            "message", e.getMessage()
                    )
            );
        }
    }

    /*
     * =====================================================
     * EDIT SALE FORM
     * =====================================================
     */

    @GetMapping("/sales/{saleId:\\d+}/edit")
    public String abrirEdicao(
            @PathVariable Long saleId,
            Model model,
            HttpSession session) {

        Sales venda =
                salesService.buscarVendaPorId(saleId);

        Season saleSeason =
                obterTemporadaDaVenda(venda);

        Season selectedSeason =
                obterTemporada(session);

        /*
         * A venda deve pertencer
         * a temporada selecionada.
         */
        if (!selectedSeason.getId().equals(
                venda.getSeasonId())) {

            return "redirect:/sales";
        }

        boolean operational =
                temporadaAtiva(saleSeason);

        boolean historical =
                temporadaHistoricaEditavel(saleSeason);

        if (!operational && !historical) {

            return "redirect:/sales/" + saleId;
        }

        prepararFormulario(model);

        model.addAttribute(
                "sale",
                venda
        );

        model.addAttribute(
                "saleItems",
                salesService.listarItensDaVenda(saleId)
        );

        model.addAttribute(
                "customer",
                customerService.getCustomerById(
                        venda.getCustomerId()
                )
        );

        model.addAttribute(
                "editMode",
                true
        );

        model.addAttribute(
                "historicalCorrection",
                historical
        );

        model.addAttribute(
                "historicalSeason",
                historical
        );

        model.addAttribute(
                "selectedSeason",
                selectedSeason
        );

        return "sales-form";
    }

    /*
     * =====================================================
     * UPDATE SALE
     * =====================================================
     */

    @PostMapping("/sales/{saleId:\\d+}/edit")
    @ResponseBody
    public ResponseEntity<?> salvarEdicao(
            @PathVariable Long saleId,
            @RequestBody SaleRequest request,
            HttpSession session) {

        try {

            Sales vendaExistente =
                    salesService.buscarVendaPorId(saleId);

            Season saleSeason =
                    obterTemporadaDaVenda(
                            vendaExistente
                    );

            Season selectedSeason =
                    obterTemporada(session);

            if (!selectedSeason.getId().equals(
                    vendaExistente.getSeasonId())) {

                throw new IllegalArgumentException(
                        "Sale does not belong "
                        + "to selected season."
                );
            }

            Sales venda;

            /*
             * Temporada ativa:
             * edicao operacional.
             */
            if (temporadaAtiva(saleSeason)) {

                venda = salesService.editarVenda(
                        saleId,
                        request
                );

            /*
             * 2024 e 2025:
             * correcao sem movimentar estoque.
             */
            } else if (
                    temporadaHistoricaEditavel(saleSeason)
            ) {

                venda =
                        salesService.corrigirVendaHistorica(
                                saleId,
                                request
                        );

            } else {

                throw new IllegalArgumentException(
                        "Sale cannot be edited "
                        + "in this season."
                );
            }

            return ResponseEntity.ok(
                    Map.of(
                            "success", true,
                            "saleId", venda.getId()
                    )
            );

        } catch (IllegalArgumentException |
                 IllegalStateException e) {

            return ResponseEntity.badRequest().body(
                    Map.of(
                            "success", false,
                            "message", e.getMessage()
                    )
            );
        }
    }

    /*
     * =====================================================
     * SALE INFORMATION
     * =====================================================
     */

    @GetMapping("/sales/{saleId:\\d+}")
    public String detalhesVenda(
            @PathVariable Long saleId,
            Model model) {

        Sales venda =
                salesService.buscarVendaPorId(saleId);

        Season saleSeason =
                obterTemporadaDaVenda(venda);

        model.addAttribute(
                "sale",
                venda
        );

        model.addAttribute(
                "items",
                salesService.listarItensDaVenda(
                        saleId
                )
        );

        model.addAttribute(
                "customer",
                customerService.getCustomerById(
                        venda.getCustomerId()
                )
        );

        model.addAttribute(
                "products",
                productRepository.findAll()
        );

        model.addAttribute(
                "jarTypes",
                jarTypeRepository.findAll()
        );

        boolean operational =
                temporadaAtiva(saleSeason);

        boolean historical =
                temporadaHistoricaEditavel(saleSeason);

        /*
         * Editar:
         * 2024, 2025 e 2026.
         */
        model.addAttribute(
                "canEdit",
                operational || historical
        );

        /*
         * Excluir:
         * somente temporada ativa.
         */
        model.addAttribute(
                "canDelete",
                operational
        );

        model.addAttribute(
                "historicalCorrection",
                historical
        );

        return "sale-information";
    }

    /*
     * =====================================================
     * DELETE SALE
     * =====================================================
     *
     * Somente a temporada ativa.
     */

    @PostMapping("/sales/{saleId:\\d+}/delete")
    @ResponseBody
    public ResponseEntity<?> excluirVenda(
            @PathVariable Long saleId,
            HttpSession session) {

        try {

            Sales venda =
                    salesService.buscarVendaPorId(saleId);

            Season saleSeason =
                    obterTemporadaDaVenda(venda);

            Season selectedSeason =
                    obterTemporada(session);

            if (!selectedSeason.getId().equals(
                    venda.getSeasonId())) {

                throw new IllegalArgumentException(
                        "Sale does not belong "
                        + "to selected season."
                );
            }

            if (!temporadaAtiva(saleSeason)) {

                throw new IllegalArgumentException(
                        "Sales can be deleted only "
                        + "in the active season."
                );
            }

            salesService.excluirVenda(
                    saleId
            );

            return ResponseEntity.ok(
                    Map.of(
                            "success", true,
                            "message",
                            "Sale deleted successfully."
                    )
            );

        } catch (IllegalArgumentException |
                 IllegalStateException e) {

            return ResponseEntity.badRequest().body(
                    Map.of(
                            "success", false,
                            "message", e.getMessage()
                    )
            );
        }
    }

    /*
     * =====================================================
     * GENERATE RECEIPT
     * =====================================================
     */

    @GetMapping("/sales/{saleId:\\d+}/receipt")
    @ResponseBody
    public ResponseEntity<byte[]> gerarRecibo(
            @PathVariable Long saleId)
            throws IOException {

        byte[] pdf =
                receiptPdfService.gerarRecibo(
                        saleId
                );

        String fileName =
                "MysticRiverHoney_Receipt_"
                + saleId + ".pdf";

        return ResponseEntity.ok()
                .header(
                        HttpHeaders.CONTENT_DISPOSITION,
                        "inline; filename=\""
                        + fileName + "\""
                )
                .contentType(
                        MediaType.APPLICATION_PDF
                )
                .body(pdf);
    }

    /*
     * =====================================================
     * EXPORT SALES PDF
     * =====================================================
     */

    @GetMapping("/sales/export-pdf")
    @ResponseBody
    public ResponseEntity<byte[]> exportarSalesPdf(
            HttpSession session)
            throws IOException {

        Season selectedSeason =
                obterTemporada(session);

        byte[] pdf =
                salesReportPdfService.gerarRelatorio(
                        selectedSeason.getId()
                );

        String fileName =
                "MysticRiverHoney_Sales_"
                + selectedSeason.getYear()
                + ".pdf";

        return ResponseEntity.ok()
                .header(
                        HttpHeaders.CONTENT_DISPOSITION,
                        "inline; filename=\""
                        + fileName + "\""
                )
                .contentType(
                        MediaType.APPLICATION_PDF
                )
                .body(pdf);
    }
}