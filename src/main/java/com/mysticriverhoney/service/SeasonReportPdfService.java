package com.mysticriverhoney.service;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;
import java.util.Map;

import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDPage;
import org.apache.pdfbox.pdmodel.PDPageContentStream;
import org.apache.pdfbox.pdmodel.common.PDRectangle;
import org.apache.pdfbox.pdmodel.font.PDType1Font;
import org.apache.pdfbox.pdmodel.font.Standard14Fonts;
import org.apache.pdfbox.pdmodel.graphics.image.PDImageXObject;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.mysticriverhoney.entity.Season;
import com.mysticriverhoney.service.ProductionService.HoneySummary;
import com.mysticriverhoney.service.ReportsService.SalesSummary;

/*
 * =====================================================
 * MYSTIC RIVER HONEY
 * SEASON REPORT PDF SERVICE
 * =====================================================
 *
 * Gera os relatorios PDF das temporadas.
 *
 * REGRAS:
 *
 * - Somente leitura.
 * - Nao modifica MySQL.
 * - Nao movimenta Products ou Inventory.
 * - Valores desconhecidos permanecem em branco.
 * - Zeros confirmados continuam aparecendo.
 *
 * TEMPORADA 2015:
 *
 * Inclui as informacoes recuperadas das fotografias
 * originais de George.
 *
 * As vendas historicas sao referencias documentais.
 * Nao sao somadas novamente aos valores operacionais.
 */
@Service
public class SeasonReportPdfService {

    /*
     * =====================================================
     * CORES E DIMENSOES
     * =====================================================
     */

    private static final int[] MARROM = {92, 59, 32};
    private static final int[] DOURADO = {229, 165, 0};
    private static final int[] CREME = {255, 245, 223};
    private static final int[] VERDE = {38, 115, 77};

    private static final float MARGEM = 45;
    private static final float LARGURA = 612;
    private static final float ALTURA = 792;

    private static final PDType1Font NORMAL =
            new PDType1Font(
                    Standard14Fonts.FontName.HELVETICA
            );

    private static final PDType1Font BOLD =
            new PDType1Font(
                    Standard14Fonts.FontName.HELVETICA_BOLD
            );

    /*
     * =====================================================
     * SERVICES
     * =====================================================
     */

    private final ReportsService reportsService;
    private final SeasonService seasonService;
    private final HistoricalRecordsService historicalRecordsService;

    public SeasonReportPdfService(
            ReportsService reportsService,
            SeasonService seasonService,
            HistoricalRecordsService historicalRecordsService) {

        this.reportsService = reportsService;
        this.seasonService = seasonService;
        this.historicalRecordsService = historicalRecordsService;
    }

    /*
     * =====================================================
     * GERAR RELATORIO
     * =====================================================
     */

    @Transactional(readOnly = true)
    public byte[] gerarRelatorio(Long seasonId)
            throws IOException {

        Season season = seasonService
                .getSeasonById(seasonId)
                .orElseThrow(() ->
                        new IllegalArgumentException(
                                "Season not found."
                        )
                );

        /*
         * Consulta os dados normais da temporada.
         */
        BigDecimal revenue =
                reportsService.calcularTotalVendas(seasonId);

        BigDecimal expenses =
                reportsService.calcularTotalDespesas(seasonId);

        BigDecimal profit =
                reportsService.calcularLucro(seasonId);

        BigDecimal margin =
                reportsService.calcularMargemLucro(seasonId);

        HoneySummary production =
                reportsService.calcularResumoProducao(seasonId);

        SalesSummary sales =
                reportsService.calcularResumoVendas(seasonId);

        Map<String, BigDecimal> expensesByCategory =
                reportsService.calcularDespesasPorCategoria(
                        seasonId
                );

        BigDecimal laborHours =
                reportsService.calcularTotalHoras(seasonId);

        BigDecimal profitPerHour =
                reportsService.calcularLucroPorHora(seasonId);

        /*
         * Registros historicos com ano confirmado.
         */
        List<Map<String, String>> historicalRecords =
                historicalRecordsService.listarPorTemporada(
                        season.getYear()
                );

        /*
         * Cria o documento em memoria.
         */
        try (
                PDDocument document = new PDDocument();

                ByteArrayOutputStream output =
                        new ByteArrayOutputStream()
        ) {

            PdfWriter writer =
                    new PdfWriter(
                            document,
                            season.getYear().toString()
                    );

            try {

                writer.novaPagina();
                writer.desenharCabecalho(season);

                /*
                 * =========================================
                 * FINANCIAL SUMMARY
                 * =========================================
                 *
                 * Para 2015, o valor historico de receita
                 * sera apresentado em secao separada.
                 *
                 * Nao misturamos a receita documentada
                 * com vendas operacionais inexistentes.
                 */

                writer.tituloSecao("FINANCIAL SUMMARY");

                writer.linha(
                        "Total Revenue",
                        dinheiro(revenue)
                );

                writer.linha(
                        "Total Expenses",
                        dinheiro(expenses)
                );

                writer.linhaDestaque(
                        "Net Profit",
                        dinheiro(profit)
                );

                writer.linha(
                        "Profit Margin",
                        porcentagem(margin)
                );

                /*
                 * =========================================
                 * PRODUCTION SUMMARY
                 * =========================================
                 */

                writer.tituloSecao("PRODUCTION SUMMARY");

                if (production != null) {

                    writer.linha(
                            "Light Honey Produced",
                            libras(production.getLightProduced())
                    );

                    writer.linha(
                            "Dark Honey Produced",
                            libras(production.getDarkProduced())
                    );

                    writer.linhaDestaque(
                            "Total Honey Produced",
                            libras(production.getTotalProduced())
                    );

                    writer.linha(
                            "Light Honey Purchased",
                            libras(production.getLightPurchased())
                    );

                    writer.linha(
                            "Dark Honey Purchased",
                            libras(production.getDarkPurchased())
                    );

                    writer.linha(
                            "Historical Purchased Honey",
                            libras(production.getHistoricalPurchased())
                    );

                    writer.linha(
                            "Unclassified Purchased Honey",
                            libras(production.getUnclassifiedPurchased())
                    );

                    writer.linhaDestaque(
                            "Total Honey Purchased",
                            libras(production.getTotalPurchased())
                    );

                    writer.linhaDestaque(
                            "Total Honey Received",
                            libras(production.getTotalReceived())
                    );
                }

                writer.nota(
                        "Total Received is not the current stock balance."
                );

                /*
                 * =========================================
                 * SALES SUMMARY
                 * =========================================
                 */

                writer.tituloSecao("SALES SUMMARY");

                boolean hasSales =
                        sales != null && sales.isHasSales();

                writer.linha(
                        "Total Sales",
                        hasSales
                                ? String.valueOf(sales.getTotalSales())
                                : ""
                );

                writer.linha(
                        "Total Jars Sold",
                        hasSales
                                ? String.valueOf(sales.getTotalJarsSold())
                                : ""
                );

                writer.linha(
                        "Light Honey Sold",
                        hasSales
                                ? libras(sales.getLightHoneySold())
                                : ""
                );

                writer.linha(
                        "Dark Honey Sold",
                        hasSales
                                ? libras(sales.getDarkHoneySold())
                                : ""
                );

                writer.linhaDestaque(
                        "Total Honey Sold",
                        hasSales
                                ? libras(sales.getTotalHoneySold())
                                : ""
                );

                writer.linhaDestaque(
                        "Total Sales Revenue",
                        sales == null
                                ? ""
                                : dinheiro(sales.getTotalRevenue())
                );

                /*
                 * =========================================
                 * EXPENSES BY CATEGORY
                 * =========================================
                 */

                writer.tituloSecao("EXPENSES BY CATEGORY");

                if (expensesByCategory == null
                        || expensesByCategory.isEmpty()) {

                    writer.nota(
                            "No documented expenses available."
                    );

                } else {

                    for (Map.Entry<String, BigDecimal> entry
                            : expensesByCategory.entrySet()) {

                        writer.linha(
                                entry.getKey(),
                                dinheiro(entry.getValue())
                        );
                    }
                }

                writer.linhaDestaque(
                        "Total Expenses",
                        dinheiro(expenses)
                );

                /*
                 * =========================================
                 * LABOR SUMMARY
                 * =========================================
                 */

                writer.tituloSecao("LABOR SUMMARY");

                writer.linha(
                        "Total Labor Hours",
                        laborHours != null
                                && laborHours.compareTo(
                                        BigDecimal.ZERO
                                ) > 0
                                ? numero(laborHours) + " hours"
                                : ""
                );

                writer.linhaDestaque(
                        "Profit per Hour",
                        dinheiro(profitPerHour)
                );

                writer.nota(
                        "Labor hours are not financial expenses."
                );

                /*
                 * =========================================
                 * HISTORICAL RECORDS
                 * =========================================
                 *
                 * Mantem a funcionalidade ja testada
                 * para 2003, 2014, 2025 e 2026.
                 */

                if (!historicalRecords.isEmpty()) {

                    writer.tituloSecao("HISTORICAL RECORDS");

                    for (Map<String, String> record
                            : historicalRecords) {

                        String descricao =
                                campo(record, "description");

                        String tipo =
                                campo(record, "record_type");

                        String data =
                                campo(record, "date");

                        String quantidade =
                                campo(record, "quantity");

                        String unidade =
                                campo(record, "unit");

                        String preco =
                                campo(record, "unit_price_usd");

                        String total =
                                campo(record, "documented_total_usd");

                        String origem =
                                campo(record, "source_photo");

                        writer.linhaDestaque(
                                descricao.isBlank()
                                        ? tipo
                                        : descricao,
                                preco.isBlank()
                                        ? ""
                                        : "$" + preco
                        );

                        if (!data.isBlank()) {

                            writer.nota(
                                    "Date: " + data
                            );
                        }

                        if (!quantidade.isBlank()) {

                            writer.nota(
                                    "Quantity: " + quantidade
                                    + (unidade.isBlank()
                                            ? ""
                                            : " " + unidade)
                            );
                        }

                        if (!total.isBlank()) {

                            writer.linha(
                                    "Documented Total",
                                    "$" + total
                            );
                        }

                        if (!origem.isBlank()) {

                            writer.nota(
                                    "Source: " + origem
                            );
                        }

                        writer.espaco(7);
                    }
                }

                /*
                 * =========================================
                 * TEMPORADA 2015
                 * =========================================
                 *
                 * Apenas 2015 recebe estas secoes.
                 *
                 * Os demais PDFs continuam utilizando
                 * o relatorio normal.
                 */

                if (Integer.valueOf(2015).equals(
                        season.getYear()
                )) {

                    adicionarHistorico2015(writer);
                }

                /*
                 * =========================================
                 * REPORT NOTES
                 * =========================================
                 */

                writer.tituloSecao("REPORT NOTES");

                writer.nota(
                        "Blank values indicate unavailable information."
                );

                writer.nota(
                        "Historical records may be incomplete."
                );

            } finally {

                writer.fechar();
            }

            document.save(output);

            return output.toByteArray();
        }
    }

    /*
     * =====================================================
     * HISTORICAL SALES 2015
     * =====================================================
     *
     * Dados recuperados das fotografias.
     *
     * Nao sao novas vendas.
     * Nao alteram estoque.
     * Nao entram novamente nos totais financeiros.
     */
    private void adicionarHistorico2015(
            PdfWriter writer) throws IOException {

        /*
         * =========================================
         * HISTORICAL PRICES
         * =========================================
         */

        writer.tituloSecao("HISTORICAL PRICES - 2015");

        writer.linha("Mini 2 oz", "$2.00");
        writer.linha("4 oz", "$3.35");
        writer.linha("Antique 4 oz", "$3.85");
        writer.linha("8 oz", "$5.40");
        writer.linha("Antique 8 oz", "$5.90");
        writer.linha("1 lb", "$9.25");
        writer.linha("Bear 12 oz", "$9.00");
        writer.linha("Honey Sticks", "$0.20");
        writer.linha("Specialty 12 oz", "");

        /*
         * =========================================
         * HISTORICAL REVENUE
         * =========================================
         */

        writer.tituloSecao("HISTORICAL REVENUE - 2015");

        writer.linhaDestaque(
                "2015 Revenue",
                "$2,627.57"
        );

        writer.linha(
                "Bank Deposit Reference",
                "$2,618.32"
        );

        writer.linha(
                "Check",
                "$0.00"
        );

        writer.linha(
                "Sticks Reference",
                "$145.75"
        );

        writer.linha(
                "Shipping",
                "$11.07"
        );

        writer.linhaDestaque(
                "Total Pounds Sold",
                "290 lb"
        );

        /*
         * =========================================
         * CUSTOMER SALES
         * =========================================
         *
         * Cada entrada preserva:
         *
         * - Cliente.
         * - Quantidades documentadas.
         * - Pagamento conhecido.
         * - Conta a receber conhecida.
         *
         * Campos vazios nao representam zero.
         */

        writer.tituloSecao("HISTORICAL SALES BY CUSTOMER");

        String[][] vendas = {

            // PHOTO 1
            {"Anaya, Noey", "1x1lb; 2xBear; 14 sticks", "30.00", ""},
            {"Allen, Laurie", "5xAntique 8oz; 1x1lb", "38.75", ""},
            {"Ataii, Syrus", "10x1lb", "90.00", ""},
            {"Ataii, Syrus", "11x1lb", "101.75", ""},
            {"Aylward, Barbie", "1x1lb", "10.00", ""},
            {"Bordengale, Dennis", "", "", ""},
            {"Brazil, Susan", "1x8oz; 1x1lb; 2xBear; 5 sticks", "33.65", ""},
            {"Brady, Janice", "5xMini; 4xAntique 8oz; 4xBear", "69.60", ""},
            {"Brady, Marcel", "2xAntique 8oz; 2x1lb; 25 sticks", "35.30", ""},
            {"Burke, Nancy", "", "", ""},
            {"Braxton, Lorraine", "2xBear", "18.00", ""},
            {"Bucci, Jimmie", "", "", ""},
            {"Cane, Dick", "4x1lb", "37.00", ""},
            {"Caphrill, Phil", "", "", ""},
            {"Chadbourne, Joe", "1x1lb", "", "9.25"},
            {"Chrisos, Betty", "", "", ""},
            {"Chrisos, Nancy", "3xMini; 1x4oz", "9.35", ""},
            {"Carter, Susan", "3x4oz; 30 sticks", "16.05", ""},
            {"Chu, Ling", "2x1lb", "18.50", ""},
            {"Clobath, Jane", "6x1lb; 4xBear", "91.50", ""},
            {"Costa, Janice", "", "", ""},
            {"Dallman, Emily", "", "", ""},
            {"Davenport, Steve", "", "", ""},
            {"DeSantis, Maria", "1x1lb; 3xBear", "36.25", ""},
            {"DeSantis, Maria", "1x8oz", "5.00", ""},
            {"DeSantis, Maria", "1x1lb", "9.00", ""},

            // PHOTO 2
            {"Dennis, Kim", "", "9.25", ""},
            {"Dillon, Dean", "", "7.35", ""},
            {"Donnarumma, Lenny", "", "", ""},
            {"Dirocco, Lisa & Deb", "", "7.20", ""},
            {"Dolan, Brian", "", "27.75", ""},
            {"Edward, Viviane", "", "18.50", ""},
            {"Enos, Andrea", "", "", ""},
            {"Estey, Scott", "", "5.40", ""},
            {"Fino, Charlie", "", "", ""},
            {"Garcia, Kathy", "20xMini 2oz", "40.00", ""},
            {"Giglio, Sandra", "", "22.75", ""},
            {"Hacker, Pat", "1xBear; 20 sticks", "45.00", ""},
            {"Hammel, Nancy", "2xMini; 6x8oz; 2x1lb; 2xBear; 40 sticks", "74.40", ""},
            {"Holland, Dianne", "", "19.90", ""},
            {"Heaster, Lary", "", "9.25", ""},
            {"Hunt, John", "", "18.50", ""},
            {"Johnson, Margery", "", "20.80", ""},
            {"Johnson, Margery", "", "29.50", ""},
            {"Kepnes, Carrie", "", "12.00", ""},
            {"Kepnes, Carrie", "", "5.40", ""},
            {"Kepnes, Carrie", "", "10.80", ""},
            {"Kepnes, Carrie", "", "5.35", ""},
            {"Kepnes, Carrie", "", "50.00", ""},
            {"Kepnes, Carrie", "", "", ""},
            {"Kepnes, Carrie", "", "", ""},
            {"Langham, Shaundi", "", "36.75", ""},
            {"Lam, Chris", "10x1lb", "92.50", ""},
            {"Limardo, Melina", "10x8oz", "54.00", ""},
            {"Locke, Heather", "", "25.72", ""},
            {"Lyman, Deb", "", "", ""},
            {"Lewbuga, Ester", "", "29.90", ""},
            {"Lewbuga, Ester", "", "15.40", ""},
            {"Malouf, Dr. Shibly (Theresa)", "", "40.00", ""},
            {"Marco the Tailor", "12x1lb", "101.00", ""},
            {"Martino, Rick", "", "20.75", ""},
            {"Marino, Mike", "", "9.00", ""},
            {"McAree, Susan", "2xAntique 4oz; 1x8oz; 2 sticks", "13.50", ""},

            // PHOTO 3
            {"Wong, Sally", "1x4oz; 1x8oz", "8.75", ""},
            {"Vetere, John", "", "", ""},
            {"Vittori, Dede", "", "", ""},
            {"Yeo, Donna", "2x1lb; 3xBear", "45.50", ""},

            // PHOTO 4
            {"McAree, Susan", "4x8oz; 10 sticks", "21.00", ""},
            {"Mehr, Mahnaz", "", "", ""},
            {"McDonald, Sonia", "3x1lb", "27.75", ""},
            {"Merrill (Dr. Levy's Office)", "2x1lb", "18.50", ""},
            {"Murphy, Andrea", "", "18.00", ""},
            {"Murphy, Tim", "", "10.00", ""},
            {"Ng, June", "", "9.00", ""},
            {"Norragaarde, George", "", "5.40", ""},
            {"Nancy (Yoga)", "", "", ""},
            {"O'Dowd, Chuck", "6x1lb", "55.50", ""},
            {"O'Dowd, Chuck", "4x1lb", "37.00", ""},
            {"Palmer, Deb", "", "10.05", ""},
            {"Potts, Michelle", "1xBear; 30 sticks", "15.00", ""},
            {"Phuong (Nancy's Nails)", "", "", ""},
            {"Rao, Karen", "", "", ""},
            {"Rao, Tony", "4xAntique 4oz; 4x8oz", "37.00", ""},
            {"Rivard, Mike", "", "9.25", ""},
            {"Rossetti, Maria", "", "10.00", ""},
            {"Renda, Maryann", "", "16.20", ""},
            {"Locke, Steve", "", "18.25", ""},
            {"Rozowski, Brian", "", "9.00", ""},
            {"Ruff, Elbert", "", "16.80", ""},
            {"Sharp, Donna", "", "", ""},
            {"Shaw, Mary", "", "9.00", ""},
            {"Shaw, Mary", "", "9.25", ""},
            {"Sheppard, Alison", "", "5.00", ""},
            {"Soni, Kathy", "10x1lb", "92.50", ""},
            {"Swirbalus, Carol", "8x1lb", "74.00", ""},
            {"Simpson, Craig", "", "9.25", ""},
            {"Szymanski, Lillian", "", "", ""},
            {"Thompson, Dan", "", "37.00", ""},
            {"Toby, Elizabeth", "", "9.00", ""},
            {"Toby, Elizabeth", "", "20.00", ""},
            {"Viego-Phillips, Pat", "", "34.25", ""},
            {"Ward, Sharron", "", "", ""},
            {"Whyte, Jean", "", "9.00", ""},
            {"White, Marcy", "", "", ""}
        };

        /*
         * Cada cliente ocupa duas linhas:
         *
         * 1. Nome e pagamento.
         * 2. Embalagens e conta a receber.
         *
         * Isso evita tabelas muito largas no PDF.
         */
        for (String[] venda : vendas) {

            String cliente = venda[0];
            String embalagens = venda[1];
            String pago = venda[2];
            String receber = venda[3];

            writer.linhaDestaque(
                    cliente,
                    pago.isBlank() ? "" : "$" + pago
            );

            if (!embalagens.isBlank()) {

                writer.nota(
                        "Items: " + embalagens
                );
            }

            if (!receber.isBlank()) {

                writer.nota(
                        "Accounts Receivable: $" + receber
                );
            }

            writer.espaco(3);
        }

        /*
         * =========================================
         * BULK HONEY
         * =========================================
         */

        writer.tituloSecao("BULK HONEY - 2015");

        String[][] bulk = {
            {"Smoske, Nadine", "17.00 lb", "136.15"},
            {"Wheller, Jay", "6.00 lb", "40.00"},
            {"Cabey, Emilio", "5.00 lb", "38.75"},
            {"Cabey, Emilio", "2.63 lb", "20.00"},
            {"Cabey, Emilio", "2.45 lb", "19.00"},
            {"Cabey, Emilio", "2.56 lb", "19.80"}
        };

        for (String[] registro : bulk) {

            writer.linhaDestaque(
                    registro[0],
                    "$" + registro[2]
            );

            writer.nota(
                    "Quantity: " + registro[1]
            );
        }

        /*
         * =========================================
         * HISTORICAL QUANTITIES
         * =========================================
         */

        writer.tituloSecao("HISTORICAL SALES QUANTITIES");

        writer.linha("Mini 2 oz", "63");
        writer.linha("4 oz", "17");
        writer.linha("Antique 4 oz", "18");
        writer.linha("8 oz", "42");
        writer.linha("Antique 8 oz", "18");
        writer.linha("1 lb", "172");
        writer.linha("Bear 12 oz", "43");
        writer.linha("Honey Sticks", "729");
        writer.linha("Specialty 12 oz", "4");

        /*
         * =========================================
         * DISTRIBUTION / STOCK REFERENCES
         * =========================================
         */

        writer.tituloSecao("HISTORICAL DISTRIBUTION");

        writer.linha(
                "Miscellaneous",
                "9 x 1 lb; 245 sticks"
        );

        writer.linha(
                "Miscellaneous Recorded",
                "$103.50"
        );

        writer.linha(
                "Promotional",
                "36 sticks"
        );

        writer.linha(
                "Misc Change",
                "$7.60"
        );

        writer.nota(
                "House Stock and Basement Stock are historical references."
        );
    }

    /*
     * =====================================================
     * CAMPOS HISTORICOS
     * =====================================================
     */

    private String campo(
            Map<String, String> record,
            String chave) {

        String valor = record.get(chave);

        return valor == null ? "" : valor.trim();
    }

    /*
     * =====================================================
     * FORMATACAO
     * =====================================================
     */

    private String numero(BigDecimal value) {

        if (value == null) {
            return "";
        }

        return value
                .setScale(2, RoundingMode.HALF_UP)
                .toPlainString();
    }

    private String dinheiro(BigDecimal value) {

        return value == null
                ? ""
                : "$" + numero(value);
    }

    private String libras(BigDecimal value) {

        return value == null
                ? ""
                : numero(value) + " lb";
    }

    private String porcentagem(BigDecimal value) {

        return value == null
                ? ""
                : numero(value) + "%";
    }

    /*
     * =====================================================
     * PDF WRITER
     * =====================================================
     *
     * Responsavel por:
     *
     * - Criar paginas.
     * - Desenhar o logotipo.
     * - Controlar margens.
     * - Escrever linhas.
     * - Adicionar rodapes.
     * - Evitar sobreposicao horizontal.
     */

    private static class PdfWriter {

        private final PDDocument document;
        private final String year;

        private PDPageContentStream content;

        private float y;
        private int pageNumber = 0;

        public PdfWriter(
                PDDocument document,
                String year) {

            this.document = document;
            this.year = year;
        }

        /*
         * =========================================
         * NOVA PAGINA
         * =========================================
         */

        public void novaPagina() throws IOException {

            fechar();

            PDPage page =
                    new PDPage(PDRectangle.LETTER);

            document.addPage(page);

            content =
                    new PDPageContentStream(
                            document,
                            page
                    );

            pageNumber++;

            y = ALTURA - MARGEM;

            if (pageNumber > 1) {

                texto(
                        "MYSTIC RIVER HONEY",
                        MARGEM,
                        y,
                        12,
                        true,
                        MARROM,
                        510
                );

                y -= 25;

                texto(
                        "SEASON REPORT - " + year,
                        MARGEM,
                        y,
                        10,
                        false,
                        MARROM,
                        510
                );

                y -= 35;
            }

            desenharRodape();
        }

        /*
         * =========================================
         * CABECALHO PRINCIPAL
         * =========================================
         */

        public void desenharCabecalho(
                Season season) throws IOException {

            try (
                    InputStream logoStream =
                            SeasonReportPdfService.class
                                    .getResourceAsStream(
                                            "/static/Logo.png"
                                    )
            ) {

                if (logoStream != null) {

                    PDImageXObject logo =
                            PDImageXObject.createFromByteArray(
                                    document,
                                    logoStream.readAllBytes(),
                                    "Mystic River Honey Logo"
                            );

                    float larguraLogo = 75;

                    float alturaLogo =
                            larguraLogo
                            * logo.getHeight()
                            / logo.getWidth();

                    if (alturaLogo > 75) {

                        alturaLogo = 75;

                        larguraLogo =
                                alturaLogo
                                * logo.getWidth()
                                / logo.getHeight();
                    }

                    content.drawImage(
                            logo,
                            MARGEM,
                            y - alturaLogo,
                            larguraLogo,
                            alturaLogo
                    );
                }
            }

            texto(
                    "MYSTIC RIVER HONEY",
                    140,
                    y - 20,
                    18,
                    true,
                    MARROM,
                    420
            );

            texto(
                    "SEASON REPORT",
                    140,
                    y - 43,
                    12,
                    true,
                    DOURADO,
                    420
            );

            y -= 100;

            content.setStrokingColor(
                    DOURADO[0] / 255f,
                    DOURADO[1] / 255f,
                    DOURADO[2] / 255f
            );

            content.moveTo(MARGEM, y);

            content.lineTo(
                    LARGURA - MARGEM,
                    y
            );

            content.stroke();

            y -= 30;

            texto(
                    "Season: " + season.getYear(),
                    MARGEM,
                    y,
                    12,
                    true,
                    MARROM,
                    510
            );

            y -= 20;

            texto(
                    "Status: " + season.getStatus(),
                    MARGEM,
                    y,
                    10,
                    false,
                    MARROM,
                    510
            );

            y -= 25;
        }

        /*
         * =========================================
         * TITULO DE SECAO
         * =========================================
         */

        public void tituloSecao(
                String titulo) throws IOException {

            verificarEspaco(75);

            y -= 12;

            content.setNonStrokingColor(
                    CREME[0] / 255f,
                    CREME[1] / 255f,
                    CREME[2] / 255f
            );

            content.addRect(
                    MARGEM,
                    y - 12,
                    LARGURA - MARGEM * 2,
                    28
            );

            content.fill();

            texto(
                    titulo,
                    MARGEM + 10,
                    y - 3,
                    11,
                    true,
                    MARROM,
                    500
            );

            y -= 38;
        }

        /*
         * =========================================
         * LINHA NORMAL
         * =========================================
         */

        public void linha(
                String descricao,
                String valor) throws IOException {

            verificarEspaco(25);

            texto(
                    descricao,
                    MARGEM + 10,
                    y,
                    9,
                    false,
                    MARROM,
                    360
            );

            textoDireita(
                    valor,
                    LARGURA - MARGEM - 10,
                    y,
                    9,
                    false,
                    MARROM,
                    145
            );

            y -= 22;
        }

        /*
         * =========================================
         * LINHA EM DESTAQUE
         * =========================================
         */

        public void linhaDestaque(
                String descricao,
                String valor) throws IOException {

            verificarEspaco(28);

            texto(
                    descricao,
                    MARGEM + 10,
                    y,
                    9,
                    true,
                    MARROM,
                    360
            );

            textoDireita(
                    valor,
                    LARGURA - MARGEM - 10,
                    y,
                    9,
                    true,
                    VERDE,
                    145
            );

            y -= 26;
        }

        /*
         * =========================================
         * NOTA
         * =========================================
         */

        public void nota(
                String mensagem) throws IOException {

            verificarEspaco(20);

            texto(
                    mensagem,
                    MARGEM + 10,
                    y,
                    8,
                    false,
                    MARROM,
                    500
            );

            y -= 18;
        }

        /*
         * =========================================
         * ESPACAMENTO
         * =========================================
         */

        public void espaco(
                float altura) throws IOException {

            verificarEspaco(altura);

            y -= altura;
        }

        /*
         * =========================================
         * PAGINACAO
         * =========================================
         */

        private void verificarEspaco(
                float necessario) throws IOException {

            if (y - necessario < 65) {
                novaPagina();
            }
        }

        /*
         * =========================================
         * TEXTO SEGURO
         * =========================================
         */

        private String seguro(
                String mensagem) {

            if (mensagem == null) {
                return "";
            }

            return mensagem.replaceAll(
                    "[^\\x20-\\x7E]",
                    "?"
            );
        }

        /*
         * =========================================
         * LIMITAR LARGURA
         * =========================================
         */

        private String limitar(
                String mensagem,
                PDType1Font fonte,
                int tamanho,
                float largura) throws IOException {

            String texto = seguro(mensagem);

            if (largura <= 0) {
                return "";
            }

            if (fonte.getStringWidth(texto)
                    / 1000f * tamanho <= largura) {

                return texto;
            }

            String sufixo = "...";

            while (!texto.isEmpty()
                    && fonte.getStringWidth(
                            texto + sufixo
                    ) / 1000f * tamanho > largura) {

                texto = texto.substring(
                        0,
                        texto.length() - 1
                );
            }

            return texto + sufixo;
        }

        /*
         * =========================================
         * ESCREVER TEXTO
         * =========================================
         */

        private void texto(
                String mensagem,
                float x,
                float posY,
                int tamanho,
                boolean negrito,
                int[] cor,
                float largura) throws IOException {

            PDType1Font fonte =
                    negrito ? BOLD : NORMAL;

            String conteudo =
                    limitar(
                            mensagem,
                            fonte,
                            tamanho,
                            largura
                    );

            content.setNonStrokingColor(
                    cor[0] / 255f,
                    cor[1] / 255f,
                    cor[2] / 255f
            );

            content.beginText();

            content.setFont(
                    fonte,
                    tamanho
            );

            content.newLineAtOffset(
                    x,
                    posY
            );

            content.showText(conteudo);

            content.endText();
        }

        /*
         * =========================================
         * TEXTO ALINHADO A DIREITA
         * =========================================
         */

        private void textoDireita(
                String mensagem,
                float direita,
                float posY,
                int tamanho,
                boolean negrito,
                int[] cor,
                float largura) throws IOException {

            PDType1Font fonte =
                    negrito ? BOLD : NORMAL;

            String conteudo =
                    limitar(
                            mensagem,
                            fonte,
                            tamanho,
                            largura
                    );

            float larguraTexto =
                    fonte.getStringWidth(conteudo)
                    / 1000f
                    * tamanho;

            texto(
                    conteudo,
                    direita - larguraTexto,
                    posY,
                    tamanho,
                    negrito,
                    cor,
                    largura
            );
        }

        /*
         * =========================================
         * RODAPE
         * =========================================
         */

        private void desenharRodape()
                throws IOException {

            texto(
                    "Mystic River Honey | Season " + year,
                    MARGEM,
                    35,
                    8,
                    false,
                    MARROM,
                    360
            );

            textoDireita(
                    "Page " + pageNumber,
                    LARGURA - MARGEM,
                    35,
                    8,
                    false,
                    MARROM,
                    80
            );
        }

        /*
         * =========================================
         * FECHAR PAGINA
         * =========================================
         */

        public void fechar() throws IOException {

            if (content != null) {

                content.close();

                content = null;
            }
        }
    }
}