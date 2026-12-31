package com.mysticriverhoney.service;

import java.util.Comparator;
import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.mysticriverhoney.entity.Customer;
import com.mysticriverhoney.repository.CustomerRepository;

/*
 * =====================================================
 * CUSTOMER SERVICE
 * =====================================================
 *
 * Responsavel pelas regras de negocio dos clientes.
 *
 * FUNCIONALIDADES:
 *
 * - Consultar todos os clientes.
 * - Consultar clientes ativos.
 * - Consultar clientes inativos.
 * - Ordenar clientes alfabeticamente.
 * - Buscar cliente pelo ID.
 * - Cadastrar novos clientes.
 * - Editar informacoes.
 * - Inativar clientes.
 * - Reativar clientes.
 *
 * ORDENACAO:
 *
 * 1. First Name (A-Z).
 * 2. Last Name (A-Z).
 *
 * A ordenacao ignora diferencas entre
 * letras maiusculas e minusculas.
 *
 * IMPORTANTE:
 *
 * Clientes inativos nao sao excluidos.
 * Seus IDs permanecem preservados.
 *
 * Nenhuma alteracao e feita no banco
 * apenas para ordenar os resultados.
 */

@Service
public class CustomerService {

    private final CustomerRepository customerRepository;

    /*
     * =====================================================
     * CONSTRUCTOR
     * =====================================================
     */
    public CustomerService(
            CustomerRepository customerRepository) {

        this.customerRepository = customerRepository;
    }

    /*
     * =====================================================
     * CUSTOMER SORTING
     * =====================================================
     *
     * Comparador utilizado nas listagens.
     *
     * Primeiro organiza por First Name.
     *
     * Quando dois clientes possuem o mesmo
     * primeiro nome, utiliza Last Name.
     *
     * Campos vazios ou nulos nao causam erro.
     */
    private static final Comparator<Customer>
            CUSTOMER_NAME_COMPARATOR =

            Comparator.comparing(
                    Customer::getFirst_name,
                    Comparator.nullsLast(
                            String.CASE_INSENSITIVE_ORDER
                    )
            ).thenComparing(
                    Customer::getLast_name,
                    Comparator.nullsLast(
                            String.CASE_INSENSITIVE_ORDER
                    )
            );

    /*
     * =====================================================
     * LISTAR TODOS OS CLIENTES
     * =====================================================
     *
     * Inclui ativos e inativos.
     *
     * Mantemos este metodo porque outros
     * modulos podem depender dele.
     */
    @Transactional(readOnly = true)
    public List<Customer> getAllCustomers() {

        return customerRepository.findAll()
                .stream()
                .sorted(CUSTOMER_NAME_COMPARATOR)
                .toList();
    }

    /*
     * =====================================================
     * LISTAR CLIENTES ATIVOS
     * =====================================================
     *
     * Retorna somente clientes ativos,
     * ordenados por First Name.
     */
    @Transactional(readOnly = true)
    public List<Customer> getActiveCustomers() {

        return customerRepository.findAll()
                .stream()
                .filter(customer ->
                        Boolean.TRUE.equals(
                                customer.getActive()
                        )
                )
                .sorted(CUSTOMER_NAME_COMPARATOR)
                .toList();
    }

    /*
     * =====================================================
     * LISTAR CLIENTES INATIVOS
     * =====================================================
     *
     * Retorna somente clientes inativos,
     * ordenados por First Name.
     */
    @Transactional(readOnly = true)
    public List<Customer> getInactiveCustomers() {

        return customerRepository.findAll()
                .stream()
                .filter(customer ->
                        Boolean.FALSE.equals(
                                customer.getActive()
                        )
                )
                .sorted(CUSTOMER_NAME_COMPARATOR)
                .toList();
    }

    /*
     * =====================================================
     * BUSCAR CLIENTE PELO ID
     * =====================================================
     *
     * Funciona para clientes ativos
     * e inativos.
     */
    @Transactional(readOnly = true)
    public Customer getCustomerById(Long customerId) {

        if (customerId == null) {

            throw new IllegalArgumentException(
                    "Customer ID is required."
            );
        }

        return customerRepository.findById(customerId)
                .orElseThrow(() ->
                        new IllegalArgumentException(
                                "Customer not found."
                        )
                );
    }

    /*
     * =====================================================
     * SALVAR CLIENTE
     * =====================================================
     *
     * Utilizado para cadastro e edicao.
     *
     * Novos clientes comecam ativos.
     *
     * Clientes existentes preservam
     * seu status atual.
     */
    @Transactional
    public Customer saveCustomer(Customer customer) {

        if (customer == null) {

            throw new IllegalArgumentException(
                    "Customer information is required."
            );
        }

        /*
         * Validacao simples.
         */
        if (customer.getFirst_name() == null
                || customer.getFirst_name().isBlank()) {

            throw new IllegalArgumentException(
                    "First name is required."
            );
        }

        /*
         * Novo cliente.
         */
        if (customer.getId() == null) {

            customer.setActive(true);

            return customerRepository.save(customer);
        }

        /*
         * Cliente existente.
         *
         * Preserva o status armazenado.
         */
        Customer existente =
                getCustomerById(customer.getId());

        existente.setFirst_name(
                customer.getFirst_name()
        );

        existente.setLast_name(
                customer.getLast_name()
        );

        existente.setPhone(
                customer.getPhone()
        );

        existente.setEmail(
                customer.getEmail()
        );

        existente.setAddress(
                customer.getAddress()
        );

        existente.setCity(
                customer.getCity()
        );

        existente.setState(
                customer.getState()
        );

        existente.setZip_code(
                customer.getZip_code()
        );

        existente.setNotes(
                customer.getNotes()
        );

        return customerRepository.save(existente);
    }

    /*
     * =====================================================
     * INATIVAR CLIENTE
     * =====================================================
     *
     * Apenas altera active para false.
     *
     * Nao utiliza DELETE.
     */
    @Transactional
    public void deactivateCustomer(Long customerId) {

        Customer customer =
                getCustomerById(customerId);

        customer.setActive(false);

        customerRepository.save(customer);
    }

    /*
     * =====================================================
     * REATIVAR CLIENTE
     * =====================================================
     *
     * Permite reutilizar um cliente
     * anteriormente inativado.
     */
    @Transactional
    public void reactivateCustomer(Long customerId) {

        Customer customer =
                getCustomerById(customerId);

        customer.setActive(true);

        customerRepository.save(customer);
    }
}