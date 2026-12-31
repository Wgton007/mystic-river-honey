package com.mysticriverhoney.entity;

import java.math.BigDecimal;
import java.time.LocalDate;

import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import jakarta.persistence.Id;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Column;

import lombok.Getter;
import lombok.Setter;
import lombok.NoArgsConstructor;
import lombok.AllArgsConstructor;

/*
 * =====================================================
 * MYSTIC RIVER HONEY
 * HISTORICAL FINANCIAL RECORD
 * =====================================================
 *
 * Armazena registros historicos de George.
 *
 * Exemplos:
 *
 * - Vendas antigas sem data completa.
 * - Despesas antigas com dados incompletos.
 * - Producao historica de mel.
 * - Compras historicas de mel.
 *
 * REGRAS IMPORTANTES:
 *
 * 1. Este registro e somente historico.
 *
 * 2. Nao movimenta Products ou Inventory.
 *
 * 3. Nao altera os precos atuais.
 *
 * 4. Campos desconhecidos podem ficar null.
 *
 * 5. O ano da temporada e identificado
 *    atraves de seasonId.
 *
 * 6. Os registros podem participar dos Reports.
 *
 * 7. Nenhum valor deve ser inventado.
 *
 * =====================================================
 */

@Entity
@Table(name = "HistoricalFinancialRecord")

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class HistoricalFinancialRecord {

    /*
     * =====================================================
     * ID
     * =====================================================
     *
     * Identificador unico do registro.
     *
     * O MySQL gera automaticamente.
     */

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /*
     * =====================================================
     * SEASON
     * =====================================================
     *
     * Identifica a temporada.
     *
     * Exemplo:
     *
     * seasonId correspondente ao ano 2023.
     *
     * Nao confundir seasonId com o ano.
     */

    @Column(name = "season_id", nullable = false)
    private Long seasonId;

    /*
     * =====================================================
     * DATE
     * =====================================================
     *
     * Data original da transacao.
     *
     * Pode ficar null quando desconhecida.
     */

    @Column(name = "record_date")
    private LocalDate date;

    /*
     * =====================================================
     * RECORD TYPE
     * =====================================================
     *
     * Identifica o tipo de registro.
     *
     * Valores previstos:
     *
     * SALE
     * EXPENSE
     * PRODUCTION
     * HONEY_PURCHASE
     */

    @Column(name = "record_type",
            nullable = false,
            length = 30)
    private String recordType;

    /*
     * =====================================================
     * DESCRIPTION
     * =====================================================
     *
     * Cliente ou descricao original.
     *
     * Exemplos:
     *
     * Deb Palmer
     * Two Pails Honey
     * Honey Produced 2024
     */

    @Column(name = "description", length = 255)
    private String description;

    /*
     * =====================================================
     * QUANTITY
     * =====================================================
     *
     * Quantidade original.
     *
     * Pode representar:
     *
     * - Numero de produtos vendidos.
     * - Libras de mel.
     * - Quantidade de materiais.
     *
     * A unidade deve ser preservada
     * nas observacoes quando necessario.
     */

    @Column(name = "quantity",
            precision = 12,
            scale = 2)
    private BigDecimal quantity;

    /*
     * =====================================================
     * UNIT PRICE
     * =====================================================
     *
     * Preco ou custo unitario original.
     *
     * Pode ficar null.
     */

    @Column(name = "unit_price",
            precision = 12,
            scale = 2)
    private BigDecimal unitPrice;

    /*
     * =====================================================
     * TOTAL AMOUNT
     * =====================================================
     *
     * Valor financeiro original.
     *
     * SALE:
     * Receita da venda.
     *
     * EXPENSE:
     * Valor da despesa.
     *
     * PRODUCTION:
     * Normalmente null.
     *
     * HONEY_PURCHASE:
     * Valor da compra, quando conhecido.
     */

    @Column(name = "total_amount",
            precision = 12,
            scale = 2)
    private BigDecimal totalAmount;

    /*
     * =====================================================
     * NOTES
     * =====================================================
     *
     * Observacoes e informacoes adicionais.
     *
     * Exemplo:
     *
     * "Historical sale without exact date."
     */

    @Column(name = "notes",
            columnDefinition = "TEXT")
    private String notes;

    /*
     * =====================================================
     * SOURCE
     * =====================================================
     *
     * Identifica a origem do registro.
     *
     * Exemplos:
     *
     * 2023-Table 1.csv
     * Revenue & Expenses Tracking.xlsx
     * George handwritten notes
     */

    @Column(name = "source", length = 255)
    private String source;
}