package com.mysticriverhoney.service;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.math.BigDecimal;
import java.math.RoundingMode;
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
import com.mysticriverhoney.entity.JarType;
import com.mysticriverhoney.entity.Product;
import com.mysticriverhoney.entity.SaleItem;
import com.mysticriverhoney.entity.Sales;

import com.mysticriverhoney.repository.JarTypeRepository;
import com.mysticriverhoney.repository.ProductRepository;

/*
 * =====================================================
 * MYSTIC RIVER HONEY
 * RECEIPT PDF SERVICE
 * =====================================================
 *
 * Gera recibos de vendas em PDF.
 *
 * REGRAS:
 *
 * - Somente leitura.
 * - Nao altera vendas.
 * - Nao movimenta estoque.
 * - Preserva os valores registrados.
 * - Utiliza papel Letter.
 * - Inclui logotipo.
 * - Controla a paginacao.
 */
@Service
public class ReceiptPdfService {

    /*
     * =====================================================
     * CONFIGURACOES
     * =====================================================
     */

    private static final float PAGE_WIDTH = 612;
    private static final float PAGE_HEIGHT = 792;
    private static final float MARGIN = 45;

    private static final int[] BROWN = {92, 59, 32};
    private static final int[] GOLD = {229, 165, 0};
    private static final int[] CREAM = {255, 245, 223};
    private static final int[] GREEN = {38, 115, 77};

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
     * SERVICES E REPOSITORIES
     * =====================================================
     */

    private final SalesService salesService;
    private final CustomerService customerService;
    private final ProductRepository productRepository;
    private final JarTypeRepository jarTypeRepository;

    public ReceiptPdfService(
            SalesService salesService,
            CustomerService customerService,
            ProductRepository productRepository,
            JarTypeRepository jarTypeRepository) {

        this.salesService = salesService;
        this.customerService = customerService;
        this.productRepository = productRepository;
        this.jarTypeRepository = jarTypeRepository;
    }

    /*
     * =====================================================
     * GERAR RECIBO
     * =====================================================
     */
    @Transactional(readOnly = true)
    public byte[] gerarRecibo(Long saleId)
            throws IOException {

        Sales venda =
                salesService.buscarVendaPorId(saleId);

        List<SaleItem> itens =
                salesService.listarItensDaVenda(saleId);

        Customer cliente =
                customerService.getCustomerById(
                        venda.getCustomerId()
                );

        String primeiroNome =
                cliente.getFirst_name() == null
                        ? ""
                        : cliente.getFirst_name();

        String sobrenome =
                cliente.getLast_name() == null
                        ? ""
                        : cliente.getLast_name();

        String nomeCliente =
                (primeiroNome + " " + sobrenome).trim();

        String dataVenda =
                venda.getDate().format(
                        DateTimeFormatter.ofPattern(
                                "MM/dd/yyyy"
                        )
                );

        /*
         * Cria o PDF em memoria.
         */
        try (
                PDDocument document = new PDDocument();
                ByteArrayOutputStream output =
                        new ByteArrayOutputStream()
        ) {

            PdfWriter writer =
                    new PdfWriter(document, venda.getId());

            try {

                writer.newPage();

                /*
                 * =========================================
                 * CABECALHO
                 * =========================================
                 */
                writer.drawMainHeader();

                /*
                 * =========================================
                 * INFORMACOES DA VENDA
                 * =========================================
                 */
                writer.writeLine(
                        "Receipt #",
                        String.valueOf(venda.getId())
                );

                writer.writeLine(
                        "Date",
                        dataVenda
                );

                writer.writeLine(
                        "Customer",
                        nomeCliente
                );

                writer.space(20);

                /*
                 * =========================================
                 * PRODUTOS
                 * =========================================
                 */
                writer.drawTableHeader();

                for (SaleItem item : itens) {

                    Product produto =
                            productRepository.findById(
                                    item.getProductId()
                            ).orElseThrow();

                    JarType frasco =
                            jarTypeRepository.findById(
                                    item.getJarTypeId()
                            ).orElseThrow();

                    writer.drawItem(
                            produto.getName(),
                            frasco.getName(),
                            String.valueOf(item.getQuantity()),
                            money(item.getUnitPrice()),
                            money(item.getItemTotal())
                    );
                }

                writer.space(15);

                /*
                 * =========================================
                 * CREDITOS E DESCONTOS
                 * =========================================
                 */
                writer.writeLine(
                        "Returned Jars",
                        venda.getReturnedJars() == null
                                ? "0"
                                : String.valueOf(
                                        venda.getReturnedJars()
                                )
                );

                writer.writeLine(
                        "Jars Credit",
                        money(venda.getJarsCredit())
                );

                writer.writeLine(
                        "Special Discount",
                        money(venda.getSpecialCredit())
                );

                writer.space(15);

                /*
                 * =========================================
                 * TOTAL DA VENDA
                 * =========================================
                 */
                writer.writeTotal(
                        "TOTAL SALE",
                        money(venda.getTotalSale())
                );

                /*
                 * =========================================
                 * OBSERVACOES
                 * =========================================
                 */
                if (venda.getNotes() != null
                        && !venda.getNotes().isBlank()) {

                    writer.space(15);

                    writer.writeNote(
                            "Notes: " + venda.getNotes()
                    );
                }

                writer.space(25);

                writer.writeNote(
                        "Thank you for your purchase!"
                );

            } finally {

                writer.close();
            }

            document.save(output);

            return output.toByteArray();
        }
    }

    /*
     * =====================================================
     * FORMATACAO MONETARIA
     * =====================================================
     */
    private String money(BigDecimal value) {

        if (value == null) {
            return "$0.00";
        }

        return "$" + value
                .setScale(2, RoundingMode.HALF_UP)
                .toPlainString();
    }

    /*
     * =====================================================
     * PDF WRITER
     * =====================================================
     */
    private static class PdfWriter {

        private final PDDocument document;
        private final Long receiptId;

        private PDPageContentStream content;

        private float y;
        private int pageNumber = 0;

        public PdfWriter(
                PDDocument document,
                Long receiptId) {

            this.document = document;
            this.receiptId = receiptId;
        }

        /*
         * =========================================
         * NOVA PAGINA
         * =========================================
         */
        public void newPage() throws IOException {

            close();

            PDPage page =
                    new PDPage(PDRectangle.LETTER);

            document.addPage(page);

            content =
                    new PDPageContentStream(
                            document,
                            page
                    );

            pageNumber++;

            y = PAGE_HEIGHT - MARGIN;

            if (pageNumber > 1) {

                writeText(
                        "MYSTIC RIVER HONEY",
                        MARGIN,
                        y,
                        12,
                        true,
                        BROWN,
                        500
                );

                y -= 22;

                writeText(
                        "SALES RECEIPT #" + receiptId,
                        MARGIN,
                        y,
                        10,
                        true,
                        GOLD,
                        500
                );

                y -= 40;
            }

            drawFooter();
        }

        /*
         * =========================================
         * CABECALHO PRINCIPAL
         * =========================================
         */
        public void drawMainHeader()
                throws IOException {

            try (
                    InputStream logoStream =
                            ReceiptPdfService.class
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

                    float logoWidth = 75;

                    float logoHeight =
                            logoWidth
                            * logo.getHeight()
                            / logo.getWidth();

                    if (logoHeight > 75) {

                        logoHeight = 75;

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
                    "MYSTIC RIVER HONEY",
                    140,
                    y - 20,
                    18,
                    true,
                    BROWN,
                    420
            );

            writeText(
                    "SALES RECEIPT",
                    140,
                    y - 43,
                    12,
                    true,
                    GOLD,
                    420
            );

            y -= 100;

            content.setStrokingColor(
                    GOLD[0] / 255f,
                    GOLD[1] / 255f,
                    GOLD[2] / 255f
            );

            content.moveTo(MARGIN, y);

            content.lineTo(
                    PAGE_WIDTH - MARGIN,
                    y
            );

            content.stroke();

            y -= 30;
        }

        /*
         * =========================================
         * CABECALHO DA TABELA
         * =========================================
         */
        public void drawTableHeader()
                throws IOException {

            checkSpace(50);

            content.setNonStrokingColor(
                    CREAM[0] / 255f,
                    CREAM[1] / 255f,
                    CREAM[2] / 255f
            );

            content.addRect(
                    MARGIN,
                    y - 8,
                    PAGE_WIDTH - MARGIN * 2,
                    25
            );

            content.fill();

            writeText(
                    "PRODUCT / JAR",
                    55, y, 9, true, BROWN, 245
            );

            writeText(
                    "QTY",
                    325, y, 9, true, BROWN, 45
            );

            writeText(
                    "PRICE",
                    390, y, 9, true, BROWN, 70
            );

            writeText(
                    "TOTAL",
                    480, y, 9, true, BROWN, 80
            );

            y -= 32;
        }

        /*
         * =========================================
         * ITEM DA VENDA
         * =========================================
         */
        public void drawItem(
                String product,
                String jar,
                String quantity,
                String price,
                String total) throws IOException {

            checkSpace(50);

            writeText(
                    product,
                    55, y, 10, true, BROWN, 245
            );

            y -= 16;

            writeText(
                    jar,
                    65, y, 9, false, BROWN, 235
            );

            writeText(
                    quantity,
                    325, y, 10, false, BROWN, 45
            );

            writeText(
                    price,
                    390, y, 10, false, BROWN, 70
            );

            writeText(
                    total,
                    480, y, 10, false, BROWN, 80
            );

            y -= 30;
        }

        /*
         * =========================================
         * LINHA NORMAL
         * =========================================
         */
        public void writeLine(
                String label,
                String value) throws IOException {

            checkSpace(25);

            writeText(
                    label,
                    MARGIN + 10,
                    y,
                    10,
                    false,
                    BROWN,
                    250
            );

            writeText(
                    value,
                    330,
                    y,
                    10,
                    false,
                    BROWN,
                    225
            );

            y -= 23;
        }

        /*
         * =========================================
         * TOTAL
         * =========================================
         */
        public void writeTotal(
                String label,
                String value) throws IOException {

            checkSpace(45);

            content.setNonStrokingColor(
                    CREAM[0] / 255f,
                    CREAM[1] / 255f,
                    CREAM[2] / 255f
            );

            content.addRect(
                    MARGIN,
                    y - 12,
                    PAGE_WIDTH - MARGIN * 2,
                    35
            );

            content.fill();

            writeText(
                    label,
                    MARGIN + 10,
                    y,
                    13,
                    true,
                    BROWN,
                    300
            );

            writeText(
                    value,
                    420,
                    y,
                    13,
                    true,
                    GREEN,
                    135
            );

            y -= 50;
        }

        /*
         * =========================================
         * NOTAS
         * =========================================
         */
        public void writeNote(
                String note) throws IOException {

            checkSpace(25);

            writeText(
                    note,
                    MARGIN + 10,
                    y,
                    9,
                    false,
                    BROWN,
                    500
            );

            y -= 22;
        }

        /*
         * =========================================
         * ESPACAMENTO
         * =========================================
         */
        public void space(
                float height) throws IOException {

            checkSpace(height);

            y -= height;
        }

        /*
         * =========================================
         * PAGINACAO
         * =========================================
         */
        private void checkSpace(
                float required) throws IOException {

            if (y - required < 65) {
                newPage();
            }
        }

        /*
         * =========================================
         * TEXTO SEGURO
         * =========================================
         */
        private String safe(
                String value) {

            if (value == null) {
                return "";
            }

            return value.replaceAll(
                    "[^\\x20-\\x7E]",
                    "?"
            );
        }

        /*
         * =========================================
         * LIMITAR TEXTO
         * =========================================
         */
        private String limitText(
                String value,
                PDType1Font font,
                int fontSize,
                float maxWidth) throws IOException {

            String text = safe(value);

            if (maxWidth <= 0) {
                return "";
            }

            if (font.getStringWidth(text)
                    / 1000f * fontSize <= maxWidth) {

                return text;
            }

            String suffix = "...";

            while (!text.isEmpty()
                    && font.getStringWidth(text + suffix)
                    / 1000f * fontSize > maxWidth) {

                text = text.substring(
                        0,
                        text.length() - 1
                );
            }

            return text + suffix;
        }

        /*
         * =========================================
         * ESCREVER TEXTO
         * =========================================
         */
        private void writeText(
                String value,
                float x,
                float posY,
                int fontSize,
                boolean bold,
                int[] color,
                float maxWidth) throws IOException {

            PDType1Font font =
                    bold ? BOLD : NORMAL;

            String text =
                    limitText(
                            value,
                            font,
                            fontSize,
                            maxWidth
                    );

            content.setNonStrokingColor(
                    color[0] / 255f,
                    color[1] / 255f,
                    color[2] / 255f
            );

            content.beginText();

            content.setFont(font, fontSize);

            content.newLineAtOffset(x, posY);

            content.showText(text);

            content.endText();
        }

        /*
         * =========================================
         * RODAPE
         * =========================================
         */
        private void drawFooter()
                throws IOException {

            writeText(
                    "Mystic River Honey | Receipt #" + receiptId,
                    MARGIN,
                    35,
                    8,
                    false,
                    BROWN,
                    360
            );

            writeText(
                    "Page " + pageNumber,
                    PAGE_WIDTH - 90,
                    35,
                    8,
                    false,
                    BROWN,
                    80
            );
        }

        /*
         * =========================================
         * FECHAR PAGINA
         * =========================================
         */
        public void close() throws IOException {

            if (content != null) {

                content.close();
                content = null;
            }
        }
    }
}