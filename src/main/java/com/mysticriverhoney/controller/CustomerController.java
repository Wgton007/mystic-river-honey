package com.mysticriverhoney.controller;

import java.io.IOException;

import com.mysticriverhoney.entity.Customer;
import com.mysticriverhoney.service.CustomerService;
import com.mysticriverhoney.service.CustomerPdfService;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;

import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.ModelAttribute;

import org.springframework.web.servlet.mvc.support.RedirectAttributes;

/*
 * =====================================================
 * CUSTOMER CONTROLLER
 * =====================================================
 *
 * Responsavel pelas paginas e operacoes de clientes.
 *
 * FUNCIONALIDADES:
 *
 * - Listar clientes ativos.
 * - Listar clientes inativos.
 * - Visualizar informacoes de um cliente.
 * - Cadastrar novos clientes.
 * - Editar clientes.
 * - Inativar clientes.
 * - Reativar clientes.
 * - Exportar lista de clientes ativos em PDF.
 *
 * IMPORTANTE:
 *
 * Clientes nao sao excluidos fisicamente.
 * Isso preserva o historico de vendas.
 *
 * A exportacao PDF e somente leitura.
 */
@Controller
public class CustomerController {

    /*
     * =====================================================
     * SERVICES
     * =====================================================
     */

    private final CustomerService customerService;
    private final CustomerPdfService customerPdfService;

    /*
     * =====================================================
     * CONSTRUCTOR
     * =====================================================
     *
     * Spring injeta automaticamente os dois services.
     */
    public CustomerController(
            CustomerService customerService,
            CustomerPdfService customerPdfService) {

        this.customerService = customerService;
        this.customerPdfService = customerPdfService;
    }

    /*
     * =====================================================
     * CLIENTES ATIVOS
     * =====================================================
     *
     * GET /customers
     *
     * Exibe somente clientes ativos.
     */
    @GetMapping("/customers")
    public String showCustomers(Model model) {

        model.addAttribute(
                "customers",
                customerService.getActiveCustomers()
        );

        model.addAttribute(
                "showInactive",
                false
        );

        return "customers";
    }

    /*
     * =====================================================
     * CLIENTES INATIVOS
     * =====================================================
     *
     * GET /customers/inactive
     */
    @GetMapping("/customers/inactive")
    public String showInactiveCustomers(Model model) {

        model.addAttribute(
                "customers",
                customerService.getInactiveCustomers()
        );

        model.addAttribute(
                "showInactive",
                true
        );

        return "customers";
    }

    /*
     * =====================================================
     * CUSTOMER INFORMATION
     * =====================================================
     *
     * GET /customers/{id}
     *
     * Abre a pagina individual do cliente.
     *
     * Esta operacao e somente leitura.
     */
    @GetMapping("/customers/{id}")
    public String showCustomerInformation(
            @PathVariable Long id,
            Model model) {

        Customer customer =
                customerService.getCustomerById(id);

        model.addAttribute(
                "customer",
                customer
        );

        return "customer-information";
    }

    /*
     * =====================================================
     * NOVO CLIENTE - FORMULARIO
     * =====================================================
     *
     * GET /customers/new
     */
    @GetMapping("/customers/new")
    public String newCustomerForm(Model model) {

        model.addAttribute(
                "customer",
                new Customer()
        );

        model.addAttribute(
                "isEdit",
                false
        );

        return "customer-form";
    }

    /*
     * =====================================================
     * EDITAR CLIENTE - FORMULARIO
     * =====================================================
     *
     * GET /customers/{id}/edit
     */
    @GetMapping("/customers/{id}/edit")
    public String editCustomerForm(
            @PathVariable Long id,
            Model model) {

        Customer customer =
                customerService.getCustomerById(id);

        model.addAttribute(
                "customer",
                customer
        );

        model.addAttribute(
                "isEdit",
                true
        );

        return "customer-form";
    }

    /*
     * =====================================================
     * SALVAR CLIENTE
     * =====================================================
     *
     * POST /customers/save
     */
    @PostMapping("/customers/save")
    public String saveCustomer(
            @ModelAttribute Customer customer,
            RedirectAttributes redirectAttributes) {

        Customer savedCustomer =
                customerService.saveCustomer(customer);

        redirectAttributes.addFlashAttribute(
                "successMessage",
                "Customer saved successfully."
        );

        /*
         * Depois de salvar, abre a pagina
         * de informacoes do cliente.
         */
        return "redirect:/customers/"
                + savedCustomer.getId();
    }

    /*
     * =====================================================
     * INATIVAR CLIENTE
     * =====================================================
     *
     * POST /customers/{id}/deactivate
     */
    @PostMapping("/customers/{id}/deactivate")
    public String deactivateCustomer(
            @PathVariable Long id,
            RedirectAttributes redirectAttributes) {

        customerService.deactivateCustomer(id);

        redirectAttributes.addFlashAttribute(
                "successMessage",
                "Customer deactivated successfully."
        );

        return "redirect:/customers/inactive";
    }

    /*
     * =====================================================
     * REATIVAR CLIENTE
     * =====================================================
     *
     * POST /customers/{id}/reactivate
     */
    @PostMapping("/customers/{id}/reactivate")
    public String reactivateCustomer(
            @PathVariable Long id,
            RedirectAttributes redirectAttributes) {

        customerService.reactivateCustomer(id);

        redirectAttributes.addFlashAttribute(
                "successMessage",
                "Customer reactivated successfully."
        );

        return "redirect:/customers";
    }

    /*
     * =====================================================
     * EXPORT CUSTOMERS PDF
     * =====================================================
     *
     * GET /customers/export/pdf
     *
     * Gera um PDF contendo:
     *
     * - Logotipo Mystic River Honey.
     * - Lista de clientes ativos.
     * - Ordenacao alfabetica.
     * - Data de emissao.
     * - Paginacao.
     *
     * IMPORTANTE:
     *
     * Apenas consulta os dados.
     * Nao altera clientes ou estoque.
     */
    @GetMapping("/customers/export/pdf")
    public ResponseEntity<byte[]> exportCustomersPdf()
            throws IOException {

        /*
         * Solicita ao service a geracao do PDF.
         */
        byte[] pdf =
                customerPdfService.generateCustomersPdf();

        /*
         * Retorna o arquivo para download.
         */
        return ResponseEntity.ok()
                .header(
        HttpHeaders.CONTENT_DISPOSITION,
        "inline; filename=\"customers-list.pdf\"")
                .contentType(MediaType.APPLICATION_PDF)
                .body(pdf);
    }
}