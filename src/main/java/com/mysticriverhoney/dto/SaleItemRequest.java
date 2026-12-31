package com.mysticriverhoney.dto;

import java.math.BigDecimal;

/*
 * =====================================================
 * MYSTIC RIVER HONEY
 * SALE ITEM REQUEST
 * =====================================================
 *
 * Representa um item recebido do formulario de vendas.
 *
 * Esta classe NAO representa uma tabela do MySQL.
 *
 * Ela transporta informacoes do navegador
 * para o SalesController e SalesService.
 *
 * CAMPOS:
 *
 * itemId:
 * - null: item novo.
 * - preenchido: item existente.
 *
 * productId:
 * - Identifica Light Honey ou Dark Honey.
 *
 * jarTypeId:
 * - Identifica o modelo da jarra.
 *
 * quantity:
 * - Quantidade de jarras vendidas.
 *
 * unitPrice:
 * - Preco unitario informado no formulario.
 *
 * IMPORTANTE:
 *
 * O SalesService deve validar o preco recebido.
 *
 * O preco historico de uma venda nao deve
 * modificar os precos atuais em ProductPrice.
 *
 * =====================================================
 */

public class SaleItemRequest {

    /*
     * Identificador do item.
     *
     * Null para novos itens.
     */
    private Long itemId;

    /*
     * Identificador do produto.
     */
    private Long productId;

    /*
     * Identificador da jarra.
     */
    private Long jarTypeId;

    /*
     * Quantidade vendida.
     */
    private Integer quantity;

    /*
     * Preco unitario da venda.
     *
     * BigDecimal evita problemas de precisao
     * comuns em calculos financeiros.
     */
    private BigDecimal unitPrice;

    /*
     * =====================================================
     * CONSTRUTOR VAZIO
     * =====================================================
     *
     * Necessario para receber JSON no Spring Boot.
     */
    public SaleItemRequest() {
    }

    /*
     * =====================================================
     * GETTERS E SETTERS
     * =====================================================
     */

    public Long getItemId() {
        return itemId;
    }

    public void setItemId(Long itemId) {
        this.itemId = itemId;
    }

    public Long getProductId() {
        return productId;
    }

    public void setProductId(Long productId) {
        this.productId = productId;
    }

    public Long getJarTypeId() {
        return jarTypeId;
    }

    public void setJarTypeId(Long jarTypeId) {
        this.jarTypeId = jarTypeId;
    }

    public Integer getQuantity() {
        return quantity;
    }

    public void setQuantity(Integer quantity) {
        this.quantity = quantity;
    }

    /*
     * =====================================================
     * UNIT PRICE
     * =====================================================
     *
     * Permite receber o preco individual
     * informado no formulario.
     */

    public BigDecimal getUnitPrice() {
        return unitPrice;
    }

    public void setUnitPrice(BigDecimal unitPrice) {
        this.unitPrice = unitPrice;
    }
}