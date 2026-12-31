package com.mysticriverhoney.service;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;

import java.math.BigDecimal;
import java.math.RoundingMode;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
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

import com.mysticriverhoney.entity.Customer;
import com.mysticriverhoney.entity.SaleItem;
import com.mysticriverhoney.entity.Sales;
import com.mysticriverhoney.entity.Season;

import com.mysticriverhoney.repository.JarTypeRepository;
import com.mysticriverhoney.repository.ProductRepository;

/*
 * =====================================================
 * MYSTIC RIVER HONEY
 * SALES REPORT PDF SERVICE
 * =====================================================
 *
 * Gera relatorios de vendas por temporada.
 *
 * REGRAS:
 *
 * - Somente leitura.
 * - US Letter Landscape.
 * - Logotipo Mystic River Honey.
 * - Cores marrom e dourado.
 * - Paginacao automatica.
 * - Quebra de linha para textos longos.
 * - Valores financeiros originais.
 * - Nao movimenta estoque.
 *
 * Uma venda pode conter varios itens.
 *
 * O total da venda aparece somente
 * na primeira linha do grupo.
 */

@Service
public class SalesReportPdfService {

    /*
     * =====================================================
     * PAGE CONFIGURATION
     * =====================================================
     */

    private static final PDRectangle PAGE_SIZE =
            new PDRectangle(
                    PDRectangle.LETTER.getHeight(),
                    PDRectangle.LETTER.getWidth()
            );

    private static final float PAGE_WIDTH = 792;
    private static final float PAGE_HEIGHT = 612;

    private static final float MARGIN = 24;

    private static final float TABLE_WIDTH =
            PAGE_WIDTH - MARGIN * 2;

    private static final float FONT_SIZE = 7;

    private static final float LINE_HEIGHT = 9;

    private static final float CELL_PADDING = 4;

    private static final float MIN_ROW_HEIGHT = 22;

    private static final float BOTTOM_LIMIT = 55;

    /*
     * =====================================================
     * TABLE COLUMNS
     * =====================================================
     *
     * Soma das larguras: 744 pontos.
     */

    private static final String[] HEADERS = {
            "Date",
            "Customer",
            "Product",
            "Jar Type",
            "Qty",
            "Unit Price",
            "Credit",
            "Total"
    };

    private static final float[] WIDTHS = {
            65,
            145,
            90,
            130,
            40,
            85,
            85,
            104
    };

    /*
     * =====================================================
     * COLORS
     * =====================================================
     */

    private static final int[] BROWN = {92, 59, 32};

    private static final int[] GOLD = {223, 164, 61};

    private static final int[] CREAM = {255, 245, 223};

    private static final int[] BORDER = {229, 222, 214};

    /*
     * =====================================================
     * FONTS
     * =====================================================
     */

    private static final PDType1Font NORMAL =
            new PDType1Font(
                    Standard14Fonts.FontName.HELVETICA
            );

    private static final PDType1Font BOLD =
            new PDType1Font(
                    Standard14Fonts.FontName.HELVETICA_BOLD
            );

    private static final DateTimeFormatter DATE_FORMAT =
            DateTimeFormatter.ofPattern("MM/dd/yyyy");

    /*
     * =====================================================
     * SERVICES AND REPOSITORIES
     * =====================================================
     */

    private final SalesService salesService;

    private final SeasonService seasonService;

    private final CustomerService customerService;

    private final ProductRepository productRepository;

    private final JarTypeRepository jarTypeRepository;

    /*
     * =====================================================
     * CONSTRUCTOR
     * =====================================================
     */

    public SalesReportPdfService(
            SalesService salesService,
            SeasonService seasonService,
            CustomerService customerService,
            ProductRepository productRepository,
            JarTypeRepository jarTypeRepository) {

        this.salesService = salesService;
        this.seasonService = seasonService;
        this.customerService = customerService;
        this.productRepository = productRepository;
        this.jarTypeRepository = jarTypeRepository;
    }

    /*
     * =====================================================
     * GENERATE SALES REPORT
     * =====================================================
     */

    @Transactional(readOnly = true)
    public byte[] gerarRelatorio(Long seasonId)
            throws IOException {

        if (seasonId == null) {

            throw new IllegalArgumentException(
                    "Season ID is required."
            );
        }

        Season season = seasonService
                .getSeasonById(seasonId)
                .orElseThrow(() ->
                        new IllegalArgumentException(
                                "Season not found."
                        )
                );

        /*
         * Consulta e ordena as vendas.
         */

        List<Sales> sales = new ArrayList<>(
                salesService.listarPorTemporada(seasonId)
        );

        sales.sort(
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
         * =================================================
         * CUSTOMER NAMES
         * =================================================
         */

        Map<Long, String> customerNames =
                new HashMap<>();

        for (Customer customer :
                customerService.getAllCustomers()) {

            String first =
                    customer.getFirst_name() == null
                            ? ""
                            : customer.getFirst_name();

            String last =
                    customer.getLast_name() == null
                            ? ""
                            : customer.getLast_name();

            customerNames.put(
                    customer.getId(),
                    (first + " " + last).trim()
            );
        }

        /*
         * =================================================
         * PRODUCT NAMES
         * =================================================
         */

        Map<Long, String> productNames =
                new HashMap<>();

        productRepository.findAll().forEach(product ->
                productNames.put(
                        product.getId(),
                        product.getName()
                )
        );

        /*
         * =================================================
         * JAR NAMES
         * =================================================
         */

        Map<Long, String> jarNames =
                new HashMap<>();

        jarTypeRepository.findAll().forEach(jar ->
                jarNames.put(
                        jar.getId(),
                        jar.getName()
                )
        );

        /*
         * =================================================
         * CREATE PDF
         * =================================================
         */

        try (
                PDDocument document = new PDDocument();
                ByteArrayOutputStream output =
                        new ByteArrayOutputStream()
        ) {

            PDPage page = new PDPage(PAGE_SIZE);

            document.addPage(page);

            PDPageContentStream content =
                    new PDPageContentStream(
                            document,
                            page
                    );

            int pageNumber = 1;

            float y = drawMainHeader(
                    document,
                    content,
                    season.getYear()
            );

            y = drawTableHeader(content, y);

            BigDecimal revenue = BigDecimal.ZERO;

            /*
             * =================================================
             * SALES LOOP
             * =================================================
             */

            for (Sales sale : sales) {

                revenue = revenue.add(
                        valueOrZero(sale.getTotalSale())
                );

                List<SaleItem> items =
                        salesService.listarItensDaVenda(
                                sale.getId()
                        );

                int rowCount =
                        Math.max(1, items.size());

                /*
                 * Uma venda pode possuir varios itens.
                 */

                for (int i = 0; i < rowCount; i++) {

                    boolean first = i == 0;

                    SaleItem item =
                            items.isEmpty()
                                    ? null
                                    : items.get(i);

                    String[] values = new String[8];

                    values[0] =
                            first && sale.getDate() != null
                                    ? sale.getDate().format(
                                            DATE_FORMAT
                                    )
                                    : "";

                    values[1] =
                            first
                                    ? customerNames.getOrDefault(
                                            sale.getCustomerId(),
                                            "Unknown Customer"
                                    )
                                    : "";

                    values[2] =
                            item == null
                                    ? "No items registered"
                                    : productNames.getOrDefault(
                                            item.getProductId(),
                                            "Unknown Product"
                                    );

                    values[3] =
                            item == null
                                    ? ""
                                    : jarNames.getOrDefault(
                                            item.getJarTypeId(),
                                            "Unknown Jar"
                                    );

                    values[4] =
                            item == null ||
                            item.getQuantity() == null
                                    ? ""
                                    : item.getQuantity().toString();

                    values[5] =
                            item == null
                                    ? ""
                                    : moneyOrBlank(
                                            item.getUnitPrice()
                                    );

                    values[6] =
                            first
                                    ? money(
                                            valueOrZero(
                                                    sale.getJarsCredit()
                                            ).add(
                                                    valueOrZero(
                                                            sale.getSpecialCredit()
                                                    )
                                            )
                                    )
                                    : "";

                    values[7] =
                            first
                                    ? moneyOrBlank(
                                            sale.getTotalSale()
                                    )
                                    : "";

                    /*
                     * Prepara a quebra de linha.
                     */

                    List<List<String>> wrapped =
                            new ArrayList<>();

                    int maxLines = 1;

                    for (int column = 0;
                            column < values.length;
                            column++) {

                        List<String> lines = wrapText(
                                values[column],
                                NORMAL,
                                FONT_SIZE,
                                WIDTHS[column]
                                        - CELL_PADDING * 2
                        );

                        wrapped.add(lines);

                        maxLines = Math.max(
                                maxLines,
                                lines.size()
                        );
                    }

                    float rowHeight = Math.max(
                            MIN_ROW_HEIGHT,
                            maxLines * LINE_HEIGHT + 8
                    );

                    /*
                     * Nova pagina quando necessario.
                     */

                    if (y - rowHeight < BOTTOM_LIMIT) {

                        drawFooter(content, pageNumber);

                        content.close();

                        pageNumber++;

                        page = new PDPage(PAGE_SIZE);

                        document.addPage(page);

                        content = new PDPageContentStream(
                                document,
                                page
                        );

                        y = drawSimpleHeader(
                                content,
                                season.getYear(),
                                pageNumber
                        );

                        y = drawTableHeader(content, y);
                    }

                    drawRow(
                            content,
                            wrapped,
                            y,
                            rowHeight,
                            first
                    );

                    y -= rowHeight;
                }

                /*
                 * Pequena separacao entre vendas.
                 */

                y -= 5;
            }

            /*
             * =================================================
             * FINANCIAL SUMMARY
             * =================================================
             */

            if (y < 115) {

                drawFooter(content, pageNumber);

                content.close();

                pageNumber++;

                page = new PDPage(PAGE_SIZE);

                document.addPage(page);

                content = new PDPageContentStream(
                        document,
                        page
                );

                y = drawSimpleHeader(
                        content,
                        season.getYear(),
                        pageNumber
                );

                y = drawTableHeader(content, y);
            }

            y -= 18;

            writeText(
                    content,
                    "Number of sales: " + sales.size(),
                    MARGIN,
                    y,
                    10,
                    BOLD,
                    BROWN
            );

            y -= 25;

            writeText(
                    content,
                    "SEASON REVENUE: " + money(revenue),
                    MARGIN,
                    y,
                    13,
                    BOLD,
                    BROWN
            );

            /*
             * Rodape da ultima pagina.
             */

            drawFooter(content, pageNumber);

            content.close();

            document.save(output);

            return output.toByteArray();
        }
    }

    /*
     * =====================================================
     * MAIN HEADER
     * =====================================================
     */

    private float drawMainHeader(
            PDDocument document,
            PDPageContentStream content,
            Integer year) throws IOException {

        float y = PAGE_HEIGHT - MARGIN;

        /*
         * Logotipo.
         */

        try (
                InputStream logoStream =
                        SalesReportPdfService.class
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

                float logoWidth = 60;

                float logoHeight =
                        logoWidth
                        * logo.getHeight()
                        / logo.getWidth();

                if (logoHeight > 60) {

                    logoHeight = 60;

                    logoWidth =
                            logoHeight
                            * logo.getWidth()
                            / logo.getHeight();
                }

                content.drawImage(
                        logo,
                        MARGIN,
                        y - logoHeight,
                        logoWidth,
                        logoHeight
                );
            }
        }

        writeText(
                content,
                "MYSTIC RIVER HONEY",
                100,
                y - 18,
                17,
                BOLD,
                BROWN
        );

        writeText(
                content,
                "SALES REPORT - SEASON " + year,
                100,
                y - 40,
                12,
                BOLD,
                GOLD
        );

        String generated =
                LocalDate.now().format(
                        DATE_FORMAT
                );

        writeText(
                content,
                "Generated: " + generated,
                PAGE_WIDTH - 145,
                y - 18,
                8,
                NORMAL,
                BROWN
        );

        return y - 85;
    }

    /*
     * =====================================================
     * FOLLOWING PAGES HEADER
     * =====================================================
     */

    private float drawSimpleHeader(
            PDPageContentStream content,
            Integer year,
            int pageNumber) throws IOException {

        float y = PAGE_HEIGHT - MARGIN;

        writeText(
                content,
                "MYSTIC RIVER HONEY",
                MARGIN,
                y,
                12,
                BOLD,
                BROWN
        );

        writeText(
                content,
                "SALES REPORT - SEASON " + year,
                MARGIN,
                y - 18,
                9,
                BOLD,
                GOLD
        );

        writeText(
                content,
                "Page " + pageNumber,
                PAGE_WIDTH - 70,
                y,
                8,
                NORMAL,
                BROWN
        );

        return y - 45;
    }

    /*
     * =====================================================
     * TABLE HEADER
     * =====================================================
     */

    private float drawTableHeader(
            PDPageContentStream content,
            float y) throws IOException {

        fillRectangle(
                content,
                MARGIN,
                y - 25,
                TABLE_WIDTH,
                25,
                CREAM
        );

        float x = MARGIN;

        for (int i = 0; i < HEADERS.length; i++) {

            writeText(
                    content,
                    HEADERS[i],
                    x + CELL_PADDING,
                    y - 16,
                    8,
                    BOLD,
                    BROWN
            );

            x += WIDTHS[i];
        }

        return y - 25;
    }

    /*
     * =====================================================
     * SALES ROW
     * =====================================================
     */

    private void drawRow(
            PDPageContentStream content,
            List<List<String>> wrapped,
            float y,
            float rowHeight,
            boolean first) throws IOException {

        /*
         * Linha divisoria.
         */

        content.setStrokingColor(
                BORDER[0] / 255f,
                BORDER[1] / 255f,
                BORDER[2] / 255f
        );

        content.moveTo(
                MARGIN,
                y - rowHeight
        );

        content.lineTo(
                MARGIN + TABLE_WIDTH,
                y - rowHeight
        );

        content.stroke();

        /*
         * Conteudo das colunas.
         */

        float x = MARGIN;

        for (int i = 0; i < wrapped.size(); i++) {

            float textY = y - 12;

            PDType1Font font =
                    first && i == 7
                            ? BOLD
                            : NORMAL;

            for (String line : wrapped.get(i)) {

                writeText(
                        content,
                        line,
                        x + CELL_PADDING,
                        textY,
                        FONT_SIZE,
                        font,
                        BROWN
                );

                textY -= LINE_HEIGHT;
            }

            x += WIDTHS[i];
        }
    }

    /*
     * =====================================================
     * FOOTER
     * =====================================================
     */

    private void drawFooter(
            PDPageContentStream content,
            int pageNumber) throws IOException {

        writeText(
                content,
                "Mystic River Honey | Sales Report",
                MARGIN,
                30,
                8,
                NORMAL,
                BROWN
        );

        writeText(
                content,
                "Page " + pageNumber,
                PAGE_WIDTH - 65,
                30,
                8,
                NORMAL,
                BROWN
        );
    }

    /*
     * =====================================================
     * WRAP TEXT
     * =====================================================
     *
     * Quebra textos conforme a largura.
     */

    private List<String> wrapText(
            String value,
            PDType1Font font,
            float fontSize,
            float maxWidth) throws IOException {

        List<String> lines = new ArrayList<>();

        String text = safe(value).trim();

        if (text.isEmpty()) {

            lines.add("");
            return lines;
        }

        StringBuilder current =
                new StringBuilder();

        for (String word : text.split("\\s+")) {

            String candidate =
                    current.length() == 0
                            ? word
                            : current + " " + word;

            float width =
                    font.getStringWidth(candidate)
                    / 1000f * fontSize;

            if (width <= maxWidth) {

                current = new StringBuilder(candidate);

            } else {

                if (current.length() > 0) {

                    lines.add(current.toString());
                    current = new StringBuilder();
                }

                /*
                 * Divide palavras muito longas.
                 */

                StringBuilder part =
                        new StringBuilder();

                for (char character :
                        word.toCharArray()) {

                    String attempt =
                            part.toString() + character;

                    float attemptWidth =
                            font.getStringWidth(attempt)
                            / 1000f * fontSize;

                    if (attemptWidth > maxWidth
                            && part.length() > 0) {

                        lines.add(part.toString());
                        part = new StringBuilder();
                    }

                    part.append(character);
                }

                current = part;
            }
        }

        if (current.length() > 0) {

            lines.add(current.toString());
        }

        return lines;
    }

    /*
     * =====================================================
     * SAFE TEXT
     * =====================================================
     */

    private String safe(String value) {

        if (value == null) {
            return "";
        }

        return value.replaceAll(
                "[^\\x20-\\x7E]",
                "?"
        );
    }

    /*
     * =====================================================
     * DRAW RECTANGLE
     * =====================================================
     */

    private void fillRectangle(
            PDPageContentStream content,
            float x,
            float y,
            float width,
            float height,
            int[] color) throws IOException {

        content.setNonStrokingColor(
                color[0] / 255f,
                color[1] / 255f,
                color[2] / 255f
        );

        content.addRect(
                x,
                y,
                width,
                height
        );

        content.fill();
    }

    /*
     * =====================================================
     * WRITE TEXT
     * =====================================================
     */

    private void writeText(
            PDPageContentStream content,
            String text,
            float x,
            float y,
            float fontSize,
            PDType1Font font,
            int[] color) throws IOException {

        content.setNonStrokingColor(
                color[0] / 255f,
                color[1] / 255f,
                color[2] / 255f
        );

        content.beginText();

        content.setFont(font, fontSize);

        content.newLineAtOffset(x, y);

        content.showText(safe(text));

        content.endText();
    }

    /*
     * =====================================================
     * FINANCIAL HELPERS
     * =====================================================
     */

    private BigDecimal valueOrZero(BigDecimal value) {

        return value == null
                ? BigDecimal.ZERO
                : value;
    }

    private String money(BigDecimal value) {

        return "$" + valueOrZero(value)
                .setScale(
                        2,
                        RoundingMode.HALF_UP
                )
                .toPlainString();
    }

    private String moneyOrBlank(BigDecimal value) {

        return value == null
                ? ""
                : money(value);
    }
}