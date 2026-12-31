package com.mysticriverhoney.service;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;

import java.util.List;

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

/*
 * =====================================================
 * MYSTIC RIVER HONEY
 * CUSTOMER PDF SERVICE
 * =====================================================
 *
 * Relatorio de clientes ativos.
 *
 * REGRAS:
 *
 * - Letter Landscape.
 * - Nove colunas.
 * - First Name primeiro.
 * - Ordenacao alfabetica pelo primeiro nome.
 * - Logotipo.
 * - Cores marrom e dourado.
 * - Quebra de linha em textos longos.
 * - Paginacao automatica.
 * - Somente leitura.
 *
 * Nenhum registro e alterado.
 */

@Service
public class CustomerPdfService {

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
            PAGE_WIDTH - (MARGIN * 2);

    private static final float FONT_SIZE = 7;

    private static final float LINE_HEIGHT = 9;

    private static final float CELL_PADDING = 4;

    private static final float MIN_ROW_HEIGHT = 20;

    private static final float BOTTOM_LIMIT = 55;

    /*
     * =====================================================
     * COLUMN CONFIGURATION
     * =====================================================
     *
     * Soma das larguras = 744 pontos.
     *
     * 792 - 48 de margens = 744.
     *
     * Notes recebe a maior largura.
     */

    private static final String[] HEADERS = {
            "First Name",
            "Last Name",
            "Phone",
            "Email",
            "Address",
            "City",
            "State",
            "ZIP",
            "Notes"
    };

    private static final float[] WIDTHS = {
            85,
            75,
            75,
            110,
            95,
            65,
            35,
            45,
            159
    };

    /*
     * =====================================================
     * COLORS
     * =====================================================
     */

    private static final int[] BROWN = {92, 59, 32};
    private static final int[] GOLD = {223, 164, 61};
    private static final int[] CREAM = {255, 245, 223};
    private static final int[] WHITE = {255, 255, 255};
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

    /*
     * =====================================================
     * CUSTOMER SERVICE
     * =====================================================
     *
     * Reutiliza a ordenacao ja implementada
     * no CustomerService.
     */

    private final CustomerService customerService;

    public CustomerPdfService(
            CustomerService customerService) {

        this.customerService = customerService;
    }

    /*
     * =====================================================
     * GENERATE PDF
     * =====================================================
     */

    @Transactional(readOnly = true)
    public byte[] generateCustomersPdf()
            throws IOException {

        List<Customer> customers =
                customerService.getActiveCustomers();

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
                    content
            );

            y = drawTableHeader(content, y);

            /*
             * =================================================
             * CUSTOMER ROWS
             * =================================================
             */

            for (Customer customer : customers) {

                String[] values = {
                        safe(customer.getFirst_name()),
                        safe(customer.getLast_name()),
                        safe(customer.getPhone()),
                        safe(customer.getEmail()),
                        safe(customer.getAddress()),
                        safe(customer.getCity()),
                        safe(customer.getState()),
                        safe(customer.getZip_code()),
                        safe(customer.getNotes())
                };

                /*
                 * Calcula as linhas necessarias
                 * para cada coluna.
                 */

                List<List<String>> wrapped =
                        new java.util.ArrayList<>();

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
                 * Nova pagina quando a linha
                 * nao cabe na pagina atual.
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
                            pageNumber
                    );

                    y = drawTableHeader(content, y);
                }

                drawCustomerRow(
                        content,
                        wrapped,
                        y,
                        rowHeight
                );

                y -= rowHeight;
            }

            /*
             * Mensagem quando nao ha clientes.
             */

            if (customers.isEmpty()) {

                writeText(
                        content,
                        "No active customers found.",
                        MARGIN + 8,
                        y - 15,
                        9,
                        NORMAL,
                        BROWN
                );
            }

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
            PDPageContentStream content)
            throws IOException {

        float y = PAGE_HEIGHT - MARGIN;

        /*
         * Logotipo.
         */

        try (
                InputStream logoStream =
                        CustomerPdfService.class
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
                "CUSTOMERS LIST",
                100,
                y - 40,
                12,
                BOLD,
                GOLD
        );

        String date =
                LocalDate.now().format(
                        DateTimeFormatter.ofPattern(
                                "MM/dd/yyyy"
                        )
                );

        writeText(
                content,
                "Generated: " + date,
                PAGE_WIDTH - 145,
                y - 18,
                8,
                NORMAL,
                BROWN
        );

        y -= 85;

        return y;
    }

    /*
     * =====================================================
     * FOLLOWING PAGES HEADER
     * =====================================================
     */

    private float drawSimpleHeader(
            PDPageContentStream content,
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
                "CUSTOMERS LIST",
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
                    7,
                    BOLD,
                    BROWN
            );

            x += WIDTHS[i];
        }

        return y - 25;
    }

    /*
     * =====================================================
     * CUSTOMER ROW
     * =====================================================
     */

    private void drawCustomerRow(
            PDPageContentStream content,
            List<List<String>> wrapped,
            float y,
            float rowHeight) throws IOException {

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
         * Escreve cada coluna.
         */

        float x = MARGIN;

        for (int i = 0; i < wrapped.size(); i++) {

            float textY = y - 12;

            for (String line : wrapped.get(i)) {

                writeText(
                        content,
                        line,
                        x + CELL_PADDING,
                        textY,
                        FONT_SIZE,
                        NORMAL,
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
                "Mystic River Honey | Customers List",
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
     * Divide textos longos em varias linhas
     * de acordo com a largura da coluna.
     */

    private List<String> wrapText(
            String value,
            PDType1Font font,
            float fontSize,
            float maxWidth) throws IOException {

        List<String> lines =
                new java.util.ArrayList<>();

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

                /*
                 * Divide palavras muito longas,
                 * como emails extensos.
                 */

                StringBuilder part =
                        new StringBuilder();

                for (char character : word.toCharArray()) {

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
     *
     * Helvetica padrao nao suporta todos
     * os caracteres Unicode.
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
}