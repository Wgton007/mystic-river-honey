package com.mysticriverhoney.service;

import java.math.BigDecimal;
import java.math.RoundingMode;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.mysticriverhoney.dto.SaleRequest;
import com.mysticriverhoney.dto.SaleItemRequest;

import com.mysticriverhoney.entity.Customer;
import com.mysticriverhoney.entity.InventoryItem;
import com.mysticriverhoney.entity.JarType;
import com.mysticriverhoney.entity.Product;
import com.mysticriverhoney.entity.ProductPrice;
import com.mysticriverhoney.entity.SaleItem;
import com.mysticriverhoney.entity.Sales;
import com.mysticriverhoney.entity.Season;

import com.mysticriverhoney.repository.CustomerRepository;
import com.mysticriverhoney.repository.InventoryRepository;
import com.mysticriverhoney.repository.JarTypeRepository;
import com.mysticriverhoney.repository.ProductPriceRepository;
import com.mysticriverhoney.repository.ProductRepository;
import com.mysticriverhoney.repository.SaleItemRepository;
import com.mysticriverhoney.repository.SalesRepository;

/*
 * =====================================================
 * MYSTIC RIVER HONEY MANAGEMENT SYSTEM
 * SALES SERVICE
 * =====================================================
 *
 * REGRAS DE NEGOCIO
 *
 * TEMPORADA 2026:
 *
 * - Criar vendas.
 * - Editar vendas.
 * - Excluir vendas.
 * - Movimentar Products e Inventory.
 *
 * TEMPORADAS 2024 E 2025:
 *
 * - Criar vendas historicas manualmente.
 * - Editar vendas historicas.
 * - Preservar os precos registrados.
 * - Nao movimentar estoque atual.
 *
 * TEMPORADAS 2023 E ANTERIORES:
 *
 * - Somente consulta.
 *
 * IMPORTANTE:
 *
 * O preco de uma venda fica armazenado
 * em SaleItem.unitPrice.
 *
 * Alterar uma venda historica nao modifica
 * os precos cadastrados em ProductPrice.
 *
 * Todas as operacoes de escrita sao transacionais.
 */

@Service
public class SalesService {

    /*
     * =====================================================
     * CONSTANTES
     * =====================================================
     */

    private static final BigDecimal ZERO = BigDecimal.ZERO;

    private static final BigDecimal SIXTEEN =
            BigDecimal.valueOf(16);

    /*
     * =====================================================
     * REPOSITORIES E SERVICES
     * =====================================================
     */

    private final SalesRepository salesRepository;
    private final SaleItemRepository saleItemRepository;
    private final InventoryRepository inventoryRepository;
    private final ProductRepository productRepository;
    private final JarTypeRepository jarTypeRepository;
    private final ProductPriceRepository productPriceRepository;
    private final CustomerRepository customerRepository;
    private final SeasonService seasonService;

    /*
     * =====================================================
     * CONSTRUTOR
     * =====================================================
     */

    public SalesService(
            SalesRepository salesRepository,
            SaleItemRepository saleItemRepository,
            InventoryRepository inventoryRepository,
            ProductRepository productRepository,
            JarTypeRepository jarTypeRepository,
            ProductPriceRepository productPriceRepository,
            CustomerRepository customerRepository,
            SeasonService seasonService) {

        this.salesRepository = salesRepository;
        this.saleItemRepository = saleItemRepository;
        this.inventoryRepository = inventoryRepository;
        this.productRepository = productRepository;
        this.jarTypeRepository = jarTypeRepository;
        this.productPriceRepository = productPriceRepository;
        this.customerRepository = customerRepository;
        this.seasonService = seasonService;
    }

    /*
     * =====================================================
     * CONSULTAS
     * =====================================================
     */

    @Transactional(readOnly = true)
    public List<Sales> listarTodas() {

        return salesRepository.findAll();
    }

    @Transactional(readOnly = true)
    public List<Sales> listarPorTemporada(Long seasonId) {

        return salesRepository.findBySeasonId(seasonId);
    }

    @Transactional(readOnly = true)
    public Sales buscarVendaPorId(Long saleId) {

        if (saleId == null) {

            throw new IllegalArgumentException(
                    "Sale ID is required."
            );
        }

        return salesRepository.findById(saleId)
                .orElseThrow(() ->
                        new IllegalArgumentException(
                                "Sale not found."
                        )
                );
    }

    @Transactional(readOnly = true)
    public List<SaleItem> listarItensDaVenda(Long saleId) {

        buscarVendaPorId(saleId);

        return saleItemRepository.findBySaleId(saleId);
    }

    /*
     * =====================================================
     * VALIDAR TEMPORADAS
     * =====================================================
     */

    /*
     * Identifica se a temporada e a ativa.
     *
     * Atualmente: 2026.
     */
    private boolean temporadaAtiva(Season season) {

        if (season == null) {
            return false;
        }

        Season ativa = seasonService.getActiveSeason();

        return ativa != null
                && ativa.getId().equals(season.getId());
    }

    /*
     * Permite operacoes manuais somente
     * entre 2024 e 2026.
     */
    private boolean temporadaEditavel(Season season) {

        if (season == null) {
            return false;
        }

        int year = season.getYear();

        return year >= 2024 && year <= 2026;
    }

    /*
     * Identifica temporadas historicas
     * que nao devem movimentar estoque.
     */
    private boolean temporadaHistoricaEditavel(Season season) {

        return temporadaEditavel(season)
                && !temporadaAtiva(season);
    }

    /*
     * Busca uma temporada pelo ID.
     */
    private Season buscarTemporada(Long seasonId) {

        if (seasonId == null) {

            throw new IllegalArgumentException(
                    "Season is required."
            );
        }

        return seasonService.getSeasonById(seasonId)
                .orElseThrow(() ->
                        new IllegalArgumentException(
                                "Season not found."
                        )
                );
    }

    /*
     * Confirma que uma venda pertence
     * a temporada ativa.
     */
    private void validarTemporada(Sales venda) {

        Season season = buscarTemporada(venda.getSeasonId());

        if (!temporadaAtiva(season)) {

            throw new IllegalArgumentException(
                    "Operational sales are allowed "
                    + "only in the active season."
            );
        }
    }

    /*
     * Confirma que uma venda pertence
     * a 2024 ou 2025.
     */
    private void validarCorrecaoHistorica(Sales venda) {

        Season season = buscarTemporada(venda.getSeasonId());

        if (!temporadaHistoricaEditavel(season)) {

            throw new IllegalArgumentException(
                    "Historical correction is allowed "
                    + "only for seasons 2024 and 2025."
            );
        }
    }

    /*
     * =====================================================
     * VALIDACOES
     * =====================================================
     */

    private void validarItens(SaleRequest request) {

        if (request == null ||
                request.getItems() == null ||
                request.getItems().isEmpty()) {

            throw new IllegalArgumentException(
                    "Please add at least one item."
            );
        }

        for (SaleItemRequest item : request.getItems()) {

            if (item == null ||
                    item.getProductId() == null ||
                    item.getJarTypeId() == null ||
                    item.getQuantity() == null ||
                    item.getQuantity() <= 0) {

                throw new IllegalArgumentException(
                        "Invalid sale item."
                );
            }

            /*
             * Se o formulario enviou um preco,
             * ele precisa ser valido.
             */
            if (item.getUnitPrice() != null) {

                validarValor(item.getUnitPrice());
            }
        }
    }

    private void validarVenda(SaleRequest request) {

        validarItens(request);

        if (request.getCustomerId() == null) {

            throw new IllegalArgumentException(
                    "Please select a customer."
            );
        }

        if (request.getSaleDate() == null) {

            throw new IllegalArgumentException(
                    "Please enter a sale date."
            );
        }

        if (request.getReturnedJars() != null &&
                request.getReturnedJars() < 0) {

            throw new IllegalArgumentException(
                    "Returned jars cannot be negative."
            );
        }

        validarValor(request.getDiscountPerJar());
        validarValor(request.getSpecialDiscount());
    }

    /*
     * Valores financeiros:
     *
     * - Nao podem ser negativos.
     * - No maximo duas casas decimais.
     */
    private void validarValor(BigDecimal valor) {

        if (valor != null &&
                (valor.compareTo(ZERO) < 0 ||
                 valor.stripTrailingZeros().scale() > 2)) {

            throw new IllegalArgumentException(
                    "Invalid monetary value."
            );
        }
    }

    private Customer buscarCliente(Long customerId) {

        return customerRepository.findById(customerId)
                .orElseThrow(() ->
                        new IllegalArgumentException(
                                "Customer not found."
                        )
                );
    }

    /*
     * =====================================================
     * PRECO UNITARIO
     * =====================================================
     *
     * Se o formulario informou um preco,
     * utilizamos esse valor.
     *
     * Caso contrario, utilizamos ProductPrice.
     *
     * IMPORTANTE:
     *
     * Este metodo NAO modifica ProductPrice.
     */

    private BigDecimal obterPrecoUnitario(
            SaleItemRequest item) {

        if (item.getUnitPrice() != null) {

            validarValor(item.getUnitPrice());

            return item.getUnitPrice()
                    .setScale(2, RoundingMode.HALF_UP);
        }

        return buscarPrecoAtual(
                item.getProductId(),
                item.getJarTypeId()
        );
    }

    /*
     * =====================================================
     * MOVIMENTOS AUXILIARES
     * =====================================================
     */

    private void somar(
            Map<Long, BigDecimal> mapa,
            Long id,
            BigDecimal valor) {

        mapa.merge(id, valor, BigDecimal::add);
    }

    private void somarEmbalagem(
            Map<String, BigDecimal> mapa,
            String nome,
            BigDecimal valor) {

        mapa.merge(nome, valor, BigDecimal::add);
    }

    /*
     * Converte a capacidade da jarra
     * de oz para lb.
     *
     * Exemplo:
     *
     * 16 oz = 1 lb
     * 12 oz = 0.75 lb
     */
    private BigDecimal calcularMelConsumido(
            JarType jarType,
            int quantidade) {

        if (jarType == null ||
                jarType.getSizeOz() == null ||
                !Double.isFinite(jarType.getSizeOz()) ||
                jarType.getSizeOz() <= 0 ||
                quantidade <= 0) {

            throw new IllegalArgumentException(
                    "Invalid jar size or quantity."
            );
        }

        return BigDecimal.valueOf(jarType.getSizeOz())
                .multiply(BigDecimal.valueOf(quantidade))
                .divide(
                        SIXTEEN,
                        2,
                        RoundingMode.HALF_UP
                );
    }

    /*
     * Identifica o item de estoque
     * correspondente ao modelo da jarra.
     */
    private String identificarItemEstoque(
            Long jarTypeId,
            String tipo) {

        if (jarTypeId == null ||
                (!"jar".equals(tipo) &&
                 !"lid".equals(tipo))) {

            throw new IllegalArgumentException(
                    "Invalid jar type."
            );
        }

        if (jarTypeId.equals(1L)) {

            return tipo.equals("lid")
                    ? "16oz Round Jar Lids"
                    : "16oz Round Jar";
        }

        if (jarTypeId.equals(2L)) {

            return tipo.equals("lid")
                    ? "12oz Bear Jar Lids"
                    : "12oz Bear Jar";
        }

        if (jarTypeId.equals(3L)) {

            return tipo.equals("lid")
                    ? "12oz GS-12 Jar Lids"
                    : "12oz GS-12 Jar";
        }

        throw new IllegalArgumentException(
                "Unknown jar type."
        );
    }

    /*
     * =====================================================
     * CONSUMO DE MEL
     * =====================================================
     */

    private Map<Long, BigDecimal> calcularConsumoMel(
            List<SaleItem> itens) {

        Map<Long, BigDecimal> consumo = new TreeMap<>();

        for (SaleItem item : itens) {

            Product produto = productRepository
                    .findById(item.getProductId())
                    .orElseThrow(() ->
                            new IllegalArgumentException(
                                    "Product not found."
                            )
                    );

            if (!produto.getId().equals(1L) &&
                    !produto.getId().equals(2L)) {

                throw new IllegalArgumentException(
                        "Unsupported honey product."
                );
            }

            JarType jarra = jarTypeRepository
                    .findById(item.getJarTypeId())
                    .orElseThrow(() ->
                            new IllegalArgumentException(
                                    "Jar type not found."
                            )
                    );

            somar(
                    consumo,
                    produto.getId(),
                    calcularMelConsumido(
                            jarra,
                            item.getQuantity()
                    )
            );
        }

        return consumo;
    }

    /*
     * =====================================================
     * CONSUMO DE EMBALAGENS
     * =====================================================
     */

    private Map<String, BigDecimal> calcularConsumoEmbalagens(
            List<SaleItem> itens) {

        Map<String, BigDecimal> consumo = new TreeMap<>();

        for (SaleItem item : itens) {

            jarTypeRepository
                    .findById(item.getJarTypeId())
                    .orElseThrow(() ->
                            new IllegalArgumentException(
                                    "Jar type not found."
                            )
                    );

            BigDecimal quantidade =
                    BigDecimal.valueOf(item.getQuantity());

            somarEmbalagem(
                    consumo,
                    identificarItemEstoque(
                            item.getJarTypeId(),
                            "jar"
                    ),
                    quantidade
            );

            somarEmbalagem(
                    consumo,
                    identificarItemEstoque(
                            item.getJarTypeId(),
                            "lid"
                    ),
                    quantidade
            );
        }

        return consumo;
    }

    private Map<Long, BigDecimal> movimentosMel(
            List<SaleItem> itens) {

        Map<Long, BigDecimal> movimentos = new TreeMap<>();

        calcularConsumoMel(itens).forEach(
                (id, qtd) ->
                        somar(
                                movimentos,
                                id,
                                qtd.negate()
                        )
        );

        return movimentos;
    }

    private Map<String, BigDecimal> movimentosEmbalagens(
            List<SaleItem> itens,
            int devolvidas) {

        Map<String, BigDecimal> movimentos = new TreeMap<>();

        calcularConsumoEmbalagens(itens).forEach(
                (nome, qtd) ->
                        somarEmbalagem(
                                movimentos,
                                nome,
                                qtd.negate()
                        )
        );

        /*
         * Jarras devolvidas:
         * retornam ao estoque de 16oz.
         */
        if (devolvidas > 0) {

            somarEmbalagem(
                    movimentos,
                    "16oz Round Jar",
                    BigDecimal.valueOf(devolvidas)
            );
        }

        return movimentos;
    }

    /*
     * =====================================================
     * APLICAR MOVIMENTOS OPERACIONAIS
     * =====================================================
     *
     * Somente a temporada ativa utiliza
     * este metodo.
     *
     * Vendas historicas NAO chamam
     * aplicarMovimentos().
     */

    private void aplicarMovimentos(
            Map<Long, BigDecimal> mel,
            Map<String, BigDecimal> embalagens) {

        Map<Long, Product> produtos = new TreeMap<>();
        Map<Long, BigDecimal> saldosMel = new TreeMap<>();

        Map<String, InventoryItem> itens = new TreeMap<>();
        Map<String, BigDecimal> saldosEmbalagens =
                new TreeMap<>();

        /*
         * Bloqueia produtos para atualizacao.
         */
        for (Long id : mel.keySet()) {

            if (mel.get(id).compareTo(ZERO) == 0) {
                continue;
            }

            if (!id.equals(1L) && !id.equals(2L)) {

                throw new IllegalArgumentException(
                        "Unsupported honey product."
                );
            }

            Product produto = productRepository
                    .findByIdForUpdate(id)
                    .orElseThrow(() ->
                            new IllegalArgumentException(
                                    "Honey product not found."
                            )
                    );

            produtos.put(id, produto);
        }

        /*
         * Bloqueia embalagens para atualizacao.
         */
        for (String nome : embalagens.keySet()) {

            if (embalagens.get(nome).compareTo(ZERO) == 0) {
                continue;
            }

            InventoryItem item = inventoryRepository
                    .findByNameForUpdate(nome)
                    .orElseThrow(() ->
                            new IllegalArgumentException(
                                    "Inventory item not found: " + nome
                            )
                    );

            itens.put(nome, item);
        }

        /*
         * Calcula novos saldos de mel.
         */
        for (Long id : produtos.keySet()) {

            BigDecimal atual =
                    produtos.get(id).getAvailableQuantity();

            if (atual == null) {

                throw new IllegalStateException(
                        "Honey balance is not configured."
                );
            }

            BigDecimal saldo =
                    atual.add(mel.get(id));

            if (saldo.compareTo(ZERO) < 0) {

                throw new IllegalArgumentException(
                        "Insufficient honey quantity: "
                        + produtos.get(id).getName()
                );
            }

            saldosMel.put(
                    id,
                    saldo.setScale(
                            2,
                            RoundingMode.HALF_UP
                    )
            );
        }

        /*
         * Calcula novos saldos de embalagens.
         */
        for (String nome : itens.keySet()) {

            BigDecimal atual =
                    itens.get(nome).getQuantity();

            if (atual == null) {

                throw new IllegalStateException(
                        "Inventory quantity unavailable: " + nome
                );
            }

            BigDecimal saldo =
                    atual.add(embalagens.get(nome));

            if (saldo.compareTo(ZERO) < 0) {

                throw new IllegalArgumentException(
                        "Insufficient inventory: " + nome
                );
            }

            saldosEmbalagens.put(nome, saldo);
        }

        /*
         * Salva somente depois de validar
         * todos os saldos.
         */
        for (Long id : saldosMel.keySet()) {

            Product produto = produtos.get(id);

            produto.setAvailableQuantity(
                    saldosMel.get(id)
            );

            productRepository.save(produto);
        }

        for (String nome : saldosEmbalagens.keySet()) {

            InventoryItem item = itens.get(nome);

            item.setQuantity(
                    saldosEmbalagens.get(nome)
            );

            inventoryRepository.save(item);
        }
    }

    /*
     * =====================================================
     * FINANCEIRO
     * =====================================================
     */

    private BigDecimal creditoJarras(SaleRequest request) {

        int devolvidas =
                request.getReturnedJars() == null
                        ? 0
                        : request.getReturnedJars();

        BigDecimal porJarra =
                request.getDiscountPerJar() == null
                        ? BigDecimal.valueOf(2)
                        : request.getDiscountPerJar();

        return porJarra
                .multiply(BigDecimal.valueOf(devolvidas))
                .setScale(2, RoundingMode.HALF_UP);
    }

    private BigDecimal descontoEspecial(
            SaleRequest request) {

        return request.getSpecialDiscount() == null
                ? ZERO
                : request.getSpecialDiscount();
    }

    private BigDecimal calcularTotal(
            List<SaleItem> itens,
            BigDecimal credito,
            BigDecimal especial) {

        BigDecimal subtotal = ZERO;

        for (SaleItem item : itens) {

            subtotal = subtotal.add(
                    item.getItemTotal()
            );
        }

        BigDecimal total = subtotal
                .subtract(credito)
                .subtract(especial);

        if (total.compareTo(ZERO) < 0) {

            throw new IllegalArgumentException(
                    "Discounts cannot exceed the subtotal."
            );
        }

        return total.setScale(
                2,
                RoundingMode.HALF_UP
        );
    }

    /*
     * =====================================================
     * PRECO ATUAL
     * =====================================================
     */

    private BigDecimal buscarPrecoAtual(
            Long productId,
            Long jarTypeId) {

        ProductPrice preco = productPriceRepository
                .findByProductIdAndJarTypeId(
                        productId,
                        jarTypeId
                )
                .orElseThrow(() ->
                        new IllegalArgumentException(
                                "Product price not found."
                        )
                );

        if (preco.getPrice() == null ||
                preco.getPrice().compareTo(ZERO) < 0) {

            throw new IllegalArgumentException(
                    "Invalid product price."
            );
        }

        return preco.getPrice()
                .setScale(2, RoundingMode.HALF_UP);
    }

    /*
     * =====================================================
     * PREPARAR ITEM
     * =====================================================
     */

    private SaleItem prepararItem(
            SaleItemRequest request,
            BigDecimal precoUnitario) {

        SaleItem item = new SaleItem();

        item.setProductId(request.getProductId());
        item.setJarTypeId(request.getJarTypeId());
        item.setQuantity(request.getQuantity());

        item.setUnitPrice(precoUnitario);

        item.setItemTotal(
                precoUnitario.multiply(
                        BigDecimal.valueOf(
                                request.getQuantity()
                        )
                ).setScale(2, RoundingMode.HALF_UP)
        );

        return item;
    }

    /*
     * =====================================================
     * SALVAR NOVA VENDA
     * =====================================================
     *
     * 2026:
     * Movimenta estoque.
     *
     * 2024 e 2025:
     * Nao movimentam estoque.
     */

    @Transactional
    public Sales salvarVenda(
            SaleRequest request,
            Long selectedSeasonId) {

        validarVenda(request);

        Season season =
                buscarTemporada(selectedSeasonId);

        if (!temporadaEditavel(season)) {

            throw new IllegalArgumentException(
                    "Sales are not allowed in this season."
            );
        }

        Customer cliente =
                buscarCliente(request.getCustomerId());

        List<SaleItem> itens = new ArrayList<>();

        for (SaleItemRequest pedido : request.getItems()) {

            if (pedido.getItemId() != null) {

                throw new IllegalArgumentException(
                        "New sale items cannot have an existing ID."
                );
            }

            BigDecimal preco =
                    obterPrecoUnitario(pedido);

            itens.add(
                    prepararItem(pedido, preco)
            );
        }

        BigDecimal credito =
                creditoJarras(request);

        BigDecimal especial =
                descontoEspecial(request);

        BigDecimal total =
                calcularTotal(
                        itens,
                        credito,
                        especial
                );

        int devolvidas =
                request.getReturnedJars() == null
                        ? 0
                        : request.getReturnedJars();

        /*
         * Movimenta estoque somente
         * quando a temporada e a ativa.
         */
        if (temporadaAtiva(season)) {

            aplicarMovimentos(
                    movimentosMel(itens),
                    movimentosEmbalagens(
                            itens,
                            devolvidas
                    )
            );
        }

        Sales venda = new Sales();

        venda.setSeasonId(season.getId());
        venda.setCustomerId(cliente.getId());

        venda.setDate(
                request.getSaleDate().atStartOfDay()
        );

        venda.setReturnedJars(devolvidas);
        venda.setJarsCredit(credito);
        venda.setSpecialCredit(especial);
        venda.setTotalSale(total);
        venda.setNotes(request.getNotes());

        Sales salva =
                salesRepository.save(venda);

        for (SaleItem item : itens) {

            item.setSaleId(salva.getId());
        }

        saleItemRepository.saveAll(itens);

        return salva;
    }

    /*
     * =====================================================
     * EDITAR VENDA DA TEMPORADA ATIVA
     * =====================================================
     *
     * Mantem o comportamento original:
     *
     * - Reverte movimentos antigos.
     * - Aplica os movimentos novos.
     * - Atualiza somente a diferenca.
     *
     * O preco de itens existentes
     * permanece preservado.
     */

    @Transactional
    public Sales editarVenda(
            Long saleId,
            SaleRequest request) {

        validarVenda(request);

        Sales venda = salesRepository
                .findByIdForUpdate(saleId)
                .orElseThrow(() ->
                        new IllegalArgumentException(
                                "Sale not found."
                        )
                );

        validarTemporada(venda);

        buscarCliente(request.getCustomerId());

        List<SaleItem> antigos =
                saleItemRepository.findBySaleId(saleId);

        if (antigos.isEmpty()) {

            throw new IllegalArgumentException(
                    "Sale has no items."
            );
        }

        Map<Long, SaleItem> antigosPorId =
                new HashMap<>();

        for (SaleItem item : antigos) {

            antigosPorId.put(
                    item.getId(),
                    item
            );
        }

        Set<Long> idsUsados = new HashSet<>();

        List<SaleItem> novos = new ArrayList<>();

        for (SaleItemRequest pedido : request.getItems()) {

            BigDecimal preco;

            if (pedido.getItemId() != null) {

                SaleItem antigo =
                        antigosPorId.get(
                                pedido.getItemId()
                        );

                if (antigo == null ||
                        !idsUsados.add(antigo.getId())) {

                    throw new IllegalArgumentException(
                            "Invalid or duplicated sale item."
                    );
                }

                if (!antigo.getProductId().equals(
                        pedido.getProductId()) ||
                    !antigo.getJarTypeId().equals(
                        pedido.getJarTypeId())) {

                    throw new IllegalArgumentException(
                            "Remove the old item and add a new one "
                            + "to change its product or jar."
                    );
                }

                /*
                 * Preserva o preco do item existente.
                 */
                preco = antigo.getUnitPrice();

                if (preco == null ||
                        preco.compareTo(ZERO) < 0) {

                    throw new IllegalArgumentException(
                            "Invalid historical price."
                    );
                }

            } else {

                /*
                 * Novo item:
                 * utiliza o preco informado.
                 */
                preco = obterPrecoUnitario(pedido);
            }

            SaleItem novo =
                    prepararItem(pedido, preco);

            if (pedido.getItemId() != null) {

                novo.setId(
                        pedido.getItemId()
                );
            }

            novo.setSaleId(saleId);

            novos.add(novo);
        }

        BigDecimal credito =
                creditoJarras(request);

        BigDecimal especial =
                descontoEspecial(request);

        BigDecimal total =
                calcularTotal(
                        novos,
                        credito,
                        especial
                );

        int devolvidasAntigas =
                venda.getReturnedJars() == null
                        ? 0
                        : venda.getReturnedJars();

        int devolvidasNovas =
                request.getReturnedJars() == null
                        ? 0
                        : request.getReturnedJars();

        Map<Long, BigDecimal> mel =
                new TreeMap<>();

        movimentosMel(antigos).forEach(
                (id, qtd) ->
                        somar(
                                mel,
                                id,
                                qtd.negate()
                        )
        );

        movimentosMel(novos).forEach(
                (id, qtd) ->
                        somar(
                                mel,
                                id,
                                qtd
                        )
        );

        Map<String, BigDecimal> embalagens =
                new TreeMap<>();

        movimentosEmbalagens(
                antigos,
                devolvidasAntigas
        ).forEach(
                (nome, qtd) ->
                        somarEmbalagem(
                                embalagens,
                                nome,
                                qtd.negate()
                        )
        );

        movimentosEmbalagens(
                novos,
                devolvidasNovas
        ).forEach(
                (nome, qtd) ->
                        somarEmbalagem(
                                embalagens,
                                nome,
                                qtd
                        )
        );

        aplicarMovimentos(
                mel,
                embalagens
        );

        for (SaleItem antigo : antigos) {

            if (!idsUsados.contains(
                    antigo.getId())) {

                saleItemRepository.delete(antigo);
            }
        }

        saleItemRepository.saveAll(novos);

        venda.setCustomerId(
                request.getCustomerId()
        );

        venda.setDate(
                request.getSaleDate().atStartOfDay()
        );

        venda.setReturnedJars(
                devolvidasNovas
        );

        venda.setJarsCredit(credito);
        venda.setSpecialCredit(especial);
        venda.setTotalSale(total);
        venda.setNotes(request.getNotes());

        return salesRepository.save(venda);
    }

    /*
     * =====================================================
     * CORRIGIR VENDA HISTORICA
     * =====================================================
     *
     * Temporadas 2024 e 2025.
     *
     * Permite:
     *
     * - Corrigir quantidades.
     * - Corrigir cliente.
     * - Corrigir data.
     * - Corrigir descontos.
     * - Corrigir observacoes.
     *
     * Preserva:
     *
     * - Produtos existentes.
     * - Modelos de jarras.
     * - Precos historicos.
     *
     * NAO movimenta estoque.
     */

    @Transactional
    public Sales corrigirVendaHistorica(
            Long saleId,
            SaleRequest request) {

        validarVenda(request);

        Sales venda = salesRepository
                .findByIdForUpdate(saleId)
                .orElseThrow(() ->
                        new IllegalArgumentException(
                                "Sale not found."
                        )
                );

        validarCorrecaoHistorica(venda);

        buscarCliente(request.getCustomerId());

        List<SaleItem> antigos =
                saleItemRepository.findBySaleId(saleId);

        if (antigos.isEmpty()) {

            throw new IllegalArgumentException(
                    "Historical sale has no items to correct."
            );
        }

        Map<Long, SaleItem> antigosPorId =
                new HashMap<>();

        for (SaleItem item : antigos) {

            antigosPorId.put(
                    item.getId(),
                    item
            );
        }

        if (request.getItems().size() != antigos.size()) {

            throw new IllegalArgumentException(
                    "Historical correction must preserve "
                    + "all existing sale items."
            );
        }

        Set<Long> idsUsados = new HashSet<>();

        /*
         * Valida os itens recebidos.
         */
        for (SaleItemRequest pedido : request.getItems()) {

            if (pedido.getItemId() == null) {

                throw new IllegalArgumentException(
                        "New items cannot be added "
                        + "to historical sales."
                );
            }

            SaleItem antigo =
                    antigosPorId.get(
                            pedido.getItemId()
                    );

            if (antigo == null ||
                    !idsUsados.add(
                            pedido.getItemId()
                    )) {

                throw new IllegalArgumentException(
                        "Invalid or duplicated historical item."
                );
            }

            if (!antigo.getProductId().equals(
                    pedido.getProductId()) ||
                !antigo.getJarTypeId().equals(
                    pedido.getJarTypeId())) {

                throw new IllegalArgumentException(
                        "Product and jar type cannot be changed "
                        + "in historical corrections."
                );
            }

            if (antigo.getUnitPrice() == null ||
                    antigo.getUnitPrice().compareTo(ZERO) < 0) {

                throw new IllegalArgumentException(
                        "Historical unit price is unavailable."
                );
            }
        }

        /*
         * Atualiza somente as quantidades.
         *
         * O preco unitario permanece.
         */
        List<SaleItem> corrigidos =
                new ArrayList<>();

        for (SaleItemRequest pedido : request.getItems()) {

            SaleItem item =
                    antigosPorId.get(
                            pedido.getItemId()
                    );

            item.setQuantity(
                    pedido.getQuantity()
            );

            item.setItemTotal(
                    item.getUnitPrice()
                            .multiply(
                                    BigDecimal.valueOf(
                                            pedido.getQuantity()
                                    )
                            )
                            .setScale(
                                    2,
                                    RoundingMode.HALF_UP
                            )
            );

            corrigidos.add(item);
        }

        BigDecimal credito =
                creditoJarras(request);

        BigDecimal especial =
                descontoEspecial(request);

        BigDecimal total =
                calcularTotal(
                        corrigidos,
                        credito,
                        especial
                );

        int devolvidas =
                request.getReturnedJars() == null
                        ? 0
                        : request.getReturnedJars();

        venda.setCustomerId(
                request.getCustomerId()
        );

        venda.setDate(
                request.getSaleDate().atStartOfDay()
        );

        venda.setReturnedJars(devolvidas);
        venda.setJarsCredit(credito);
        venda.setSpecialCredit(especial);
        venda.setTotalSale(total);
        venda.setNotes(request.getNotes());

        /*
         * Salva sem movimentar Products
         * ou Inventory.
         */
        saleItemRepository.saveAll(corrigidos);

        return salesRepository.save(venda);
    }

    /*
     * =====================================================
     * EXCLUIR VENDA
     * =====================================================
     *
     * Somente temporada ativa.
     *
     * Preserva o comportamento operacional
     * original de 2026.
     */

    @Transactional
    public void excluirVenda(Long saleId) {

        Sales venda = salesRepository
                .findByIdForUpdate(saleId)
                .orElseThrow(() ->
                        new IllegalArgumentException(
                                "Sale not found."
                        )
                );

        validarTemporada(venda);

        List<SaleItem> itens =
                saleItemRepository.findBySaleId(saleId);

        if (itens.isEmpty()) {

            throw new IllegalArgumentException(
                    "Sale has no items."
            );
        }

        int devolvidas =
                venda.getReturnedJars() == null
                        ? 0
                        : venda.getReturnedJars();

        Map<Long, BigDecimal> mel =
                new TreeMap<>();

        movimentosMel(itens).forEach(
                (id, qtd) ->
                        somar(
                                mel,
                                id,
                                qtd.negate()
                        )
        );

        Map<String, BigDecimal> embalagens =
                new TreeMap<>();

        movimentosEmbalagens(
                itens,
                devolvidas
        ).forEach(
                (nome, qtd) ->
                        somarEmbalagem(
                                embalagens,
                                nome,
                                qtd.negate()
                        )
        );

        aplicarMovimentos(
                mel,
                embalagens
        );

        saleItemRepository.deleteAll(itens);
        salesRepository.delete(venda);
    }

    /*
     * =====================================================
     * VERIFICAR DISPONIBILIDADE
     * =====================================================
     *
     * Somente consulta.
     *
     * Utilizada pelas vendas operacionais.
     *
     * Vendas historicas nao precisam
     * consultar o estoque atual.
     */

    @Transactional(readOnly = true)
    public void verificarDisponibilidade(
            SaleRequest request) {

        validarItens(request);

        int devolvidas =
                request.getReturnedJars() == null
                        ? 0
                        : request.getReturnedJars();

        if (devolvidas < 0) {

            throw new IllegalArgumentException(
                    "Returned jars cannot be negative."
            );
        }

        List<SaleItem> itens =
                new ArrayList<>();

        for (SaleItemRequest pedido : request.getItems()) {

            SaleItem item = new SaleItem();

            item.setProductId(
                    pedido.getProductId()
            );

            item.setJarTypeId(
                    pedido.getJarTypeId()
            );

            item.setQuantity(
                    pedido.getQuantity()
            );

            itens.add(item);
        }

        for (Map.Entry<Long, BigDecimal> entrada :
                movimentosMel(itens).entrySet()) {

            Product produto = productRepository
                    .findById(entrada.getKey())
                    .orElseThrow(() ->
                            new IllegalArgumentException(
                                    "Honey product not found."
                            )
                    );

            if (produto.getAvailableQuantity() == null) {

                throw new IllegalStateException(
                        "Honey balance is not configured."
                );
            }

            if (produto.getAvailableQuantity()
                    .add(entrada.getValue())
                    .compareTo(ZERO) < 0) {

                throw new IllegalArgumentException(
                        "Insufficient honey quantity: "
                        + produto.getName()
                );
            }
        }

        for (Map.Entry<String, BigDecimal> entrada :
                movimentosEmbalagens(
                        itens,
                        devolvidas
                ).entrySet()) {

            InventoryItem estoque =
                    inventoryRepository
                            .findByName(
                                    entrada.getKey()
                            )
                            .orElseThrow(() ->
                                    new IllegalArgumentException(
                                            "Inventory item not found: "
                                            + entrada.getKey()
                                    )
                            );

            if (estoque.getQuantity() == null) {

                throw new IllegalStateException(
                        "Inventory quantity unavailable."
                );
            }

            if (estoque.getQuantity()
                    .add(entrada.getValue())
                    .compareTo(ZERO) < 0) {

                throw new IllegalArgumentException(
                        "Insufficient inventory: "
                        + entrada.getKey()
                );
            }
        }
    }
}