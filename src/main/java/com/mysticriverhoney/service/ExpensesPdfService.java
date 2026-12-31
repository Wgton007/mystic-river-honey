package com.mysticriverhoney.service;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;

import java.math.BigDecimal;
import java.math.RoundingMode;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;

import java.util.ArrayList;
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

import com.mysticriverhoney.entity.Expenses;
import com.mysticriverhoney.entity.Season;

/*
 * =====================================================
 * MYSTIC RIVER HONEY
 * EXPENSES PDF SERVICE
 * =====================================================
 *
 * Gera relatorios financeiros por temporada.
 *
 * REGRAS:
 *
 * - Somente leitura.
 * - Labor nao participa do relatorio.
 * - Inclui despesas historicas da temporada.
 * - Nao modifica despesas.
 * - Nao movimenta estoque.
 * - US Letter Landscape.
 * - Identidade visual marrom e dourado.
 * - Logotipo Mystic River Honey.
 * - Paginacao automatica.
 */

@Service
public class ExpensesPdfService {

    /*
     * =====================================================
     * CONFIGURACAO DA PAGINA
     * =====================================================
     */

    private static final PDRectangle PAGE_SIZE =
            new PDRectangle(792, 612);

    private static final float PAGE_WIDTH = 792;
    private static final float PAGE_HEIGHT = 612;

    private static final float MARGIN = 24;
    private static final float TABLE_WIDTH = 744;

    private static final float FONT_SIZE = 7;
    private static final float LINE_HEIGHT = 9;
    private static final float CELL_PADDING = 4;
    private static final float MIN_ROW_HEIGHT = 22;
    private static final float BOTTOM_LIMIT = 55;

    /*
     * =====================================================
     * COLUNAS
     * =====================================================
     *
     * Total: 744 pontos.
     */

    private static final String[] HEADERS = {
            "Date",
            "Category",
            "Description",
            "Supplier",
            "Qty",
            "Unit",
            "Unit Cost",
            "Total Cost",
            "Notes"
    };

    private static final float[] WIDTHS = {
            58,
            85,
            125,
            90,
            40,
            45,
            65,
            75,
            161
    };

    /*
     * =====================================================
     * CORES
     * =====================================================
     */

    private static final int[] BROWN = {92, 59, 32};
    private static final int[] GOLD = {223, 164, 61};
    private static final int[] CREAM = {255, 245, 223};
    private static final int[] BORDER = {229, 222, 214};

    /*
     * =====================================================
     * FONTES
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
     * SERVICES
     * =====================================================
     */

    private final ExpensesService expensesService;
    private final SeasonService seasonService;

    public ExpensesPdfService(
            ExpensesService expensesService,
            SeasonService seasonService) {

        this.expensesService = expensesService;
        this.seasonService = seasonService;
    }

    /*
     * =====================================================
     * GERAR RELATORIO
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
         * Consulta somente a temporada selecionada.
         */

        List<Expenses> expenses = new ArrayList<>();

        for (Expenses expense :
                expensesService.listarPorTemporada(seasonId)) {

            if (!"Labor".equalsIgnoreCase(
                    expense.getCategory())) {

                expenses.add(expense);
            }
        }

        /*
         * Cache dos nomes dos fornecedores.
         *
         * Evita consultar repetidamente o mesmo ID.
         */

        Map<Long, String> supplierNames = new HashMap<>();

        for (Expenses expense : expenses) {

            Long supplierId = expense.getSupplierId();

            if (supplierId != null &&
                    !supplierNames.containsKey(supplierId)) {

                supplierNames.put(
                        supplierId,
                        expensesService.buscarNomeFornecedor(
                                supplierId
                        )
                );
            }
        }

        /*
         * Soma somente despesas financeiras.
         */

        BigDecimal totalExpenses = BigDecimal.ZERO;

        try (
                PDDocument document = new PDDocument();
                ByteArrayOutputStream output =
                        new ByteArrayOutputStream()
        ) {

            PDPage page = new PDPage(PAGE_SIZE);
            document.addPage(page);

            PDPageContentStream content =
                    new PDPageContentStream(document, page);

            int pageNumber = 1;

            float y = drawMainHeader(
                    document,
                    content,
                    String.valueOf(season.getYear())
            );

            y = drawTableHeader(content, y);

            /*
             * =================================================
             * DESPESAS
             * =================================================
             */

            for (Expenses expense : expenses) {

                if (expense.getTotalCost() != null) {

                    totalExpenses = totalExpenses.add(
                            expense.getTotalCost()
                    );
                }

                String date = expense.getDate() == null
                        ? ""
                        : expense.getDate()
                                .toLocalDate()
                                .format(DATE_FORMAT);

                String supplier =
                        expense.getSupplierId() == null
                                ? ""
                                : supplierNames.getOrDefault(
                                        expense.getSupplierId(),
                                        ""
                                );

                String[] values = {
                        date,
                        safe(expense.getCategory()),
                        safe(expense.getDescription()),
                        safe(supplier),
                        numberOrBlank(expense.getQuantity()),
                        safe(expense.getUnit()),
                        moneyOrBlank(expense.getCost()),
                        moneyOrBlank(expense.getTotalCost()),
                        safe(expense.getNotes())
                };

                List<List<String>> wrapped =
                        new ArrayList<>();

                int maxLines = 1;

                for (int i = 0; i < values.length; i++) {

                    List<String> lines = wrapText(
                            values[i],
                            NORMAL,
                            FONT_SIZE,
                            WIDTHS[i] - CELL_PADDING * 2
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
                            String.valueOf(season.getYear()),
                            pageNumber
                    );

                    y = drawTableHeader(content, y);
                }

                drawRow(
                        content,
                        wrapped,
                        y,
                        rowHeight
                );

                y -= rowHeight;
            }

            /*
             * =================================================
             * RESUMO FINANCEIRO
             * =================================================
             */

            if (y < 125) {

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
                        String.valueOf(season.getYear()),
                        pageNumber
                );

                y = drawTableHeader(content, y);
            }

            y -= 18;

            writeText(
                    content,
                    "Number of expenses: " + expenses.size(),
                    MARGIN,
                    y,
                    10,
                    BOLD,
                    BROWN
            );

            y -= 25;

            writeText(
                    content,
                    "SEASON EXPENSES: " + money(totalExpenses),
                    MARGIN,
                    y,
                    13,
                    BOLD,
                    BROWN
            );

            drawFooter(content, pageNumber);
            content.close();

            document.save(output);

            return output.toByteArray();
        }
    }

    /*
     * =====================================================
     * CABECALHO PRINCIPAL
     * =====================================================
     */

    private float drawMainHeader(
            PDDocument document,
            PDPageContentStream content,
            String year) throws IOException {

        float y = PAGE_HEIGHT - MARGIN;

        /*
         * Logotipo.
         *
         * Utiliza o mesmo caminho do Sales Report.
         */

        try (
                InputStream logoStream =
                        ExpensesPdfService.class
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
                "EXPENSES REPORT - SEASON " + year,
                100,
                y - 40,
                12,
                BOLD,
                GOLD
        );

        writeText(
                content,
                "Generated: " +
                        LocalDate.now().format(DATE_FORMAT),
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
     * CABECALHO DAS OUTRAS PAGINAS
     * =====================================================
     */

    private float drawSimpleHeader(
            PDPageContentStream content,
            String year,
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
                "EXPENSES REPORT - SEASON " + year,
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
     * CABECALHO DA TABELA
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
     * LINHA DA DESPESA
     * =====================================================
     */

    private void drawRow(
            PDPageContentStream content,
            List<List<String>> wrapped,
            float y,
            float rowHeight) throws IOException {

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

        float x = MARGIN;

        for (int i = 0; i < wrapped.size(); i++) {

            float textY = y - 12;

            PDType1Font font =
                    i == 7 ? BOLD : NORMAL;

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
     * RODAPE
     * =====================================================
     */

    private void drawFooter(
            PDPageContentStream content,
            int pageNumber) throws IOException {

        writeText(
                content,
                "Mystic River Honey | Expenses Report",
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
     * QUEBRA DE LINHA
     * =====================================================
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

        StringBuilder current = new StringBuilder();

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

                StringBuilder part = new StringBuilder();

                for (char character : word.toCharArray()) {

                    String attempt =
                            part.toString() + character;

                    float attemptWidth =
                            font.getStringWidth(attempt)
                            / 1000f * fontSize;

                    if (attemptWidth > maxWidth &&
                            part.length() > 0) {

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
     * TEXTO SEGURO PARA PDFBOX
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
     * RETANGULO COLORIDO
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

        content.addRect(x, y, width, height);
        content.fill();
    }

    /*
     * =====================================================
     * ESCREVER TEXTO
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
     * FORMATACAO FINANCEIRA
     * =====================================================
     */

    private BigDecimal valueOrZero(BigDecimal value) {

        return value == null
                ? BigDecimal.ZERO
                : value;
    }

    private String money(BigDecimal value) {

        return "$" + valueOrZero(value)
                .setScale(2, RoundingMode.HALF_UP)
                .toPlainString();
    }

    private String moneyOrBlank(BigDecimal value) {

        return value == null ? "" : money(value);
    }

    private String numberOrBlank(BigDecimal value) {

        return value == null
                ? ""
                : value.stripTrailingZeros()
                        .toPlainString();
    }
}