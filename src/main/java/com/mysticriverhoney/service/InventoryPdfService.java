package com.mysticriverhoney.service;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Comparator;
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

import com.mysticriverhoney.entity.InventoryItem;
import com.mysticriverhoney.repository.InventoryRepository;

/*
 * =====================================================
 * MYSTIC RIVER HONEY
 * INVENTORY PDF SERVICE
 * =====================================================
 *
 * Gera o relatorio de materiais em PDF.
 *
 * REGRAS:
 *
 * - Somente leitura.
 * - Nao altera o banco de dados.
 * - Nao movimenta estoque.
 * - Honey pertence a Products.
 * - Papel Letter Landscape.
 * - Inclui Notes.
 * - Paginas criadas automaticamente.
 */
@Service
public class InventoryPdfService {

    /*
     * =====================================================
     * CONFIGURACOES DO PDF
     * =====================================================
     */

    // Letter Landscape: 11 x 8.5 polegadas.
    private static final float PAGE_WIDTH = 792;
    private static final float PAGE_HEIGHT = 612;

    private static final float MARGIN = 40;

    // Limite inferior para o conteudo.
    private static final float BOTTOM_LIMIT = 65;

    // Altura minima de cada linha.
    private static final float MIN_ROW_HEIGHT = 28;

    // Distancia entre linhas das observacoes.
    private static final float LINE_HEIGHT = 12;

    /*
     * CORES
     */

    private static final int[] BROWN = {92, 59, 32};
    private static final int[] GOLD = {223, 164, 61};
    private static final int[] CREAM = {255, 245, 223};

    /*
     * FONTES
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
     * POSICOES DAS COLUNAS
     * =====================================================
     *
     * A coluna Notes recebe mais espaco.
     */

    private static final float X_ITEM = 45;
    private static final float X_CATEGORY = 235;
    private static final float X_QUANTITY = 335;
    private static final float X_UNIT = 415;
    private static final float X_NOTES = 490;

    /*
     * LARGURAS
     */

    private static final float W_ITEM = 180;
    private static final float W_CATEGORY = 90;
    private static final float W_QUANTITY = 70;
    private static final float W_UNIT = 65;
    private static final float W_NOTES = 250;

    /*
     * =====================================================
     * REPOSITORY
     * =====================================================
     */

    private final InventoryRepository inventoryRepository;

    public InventoryPdfService(
            InventoryRepository inventoryRepository) {

        this.inventoryRepository = inventoryRepository;
    }

    /*
     * =====================================================
     * GERAR INVENTORY PDF
     * =====================================================
     */

    @Transactional(readOnly = true)
    public byte[] generateInventoryPdf()
            throws IOException {

        /*
         * Consulta os registros.
         *
         * Exclui Honey apenas da apresentacao.
         * Nenhum registro e apagado.
         */

        List<InventoryItem> items = new ArrayList<>(
                inventoryRepository.findAll()
                        .stream()
                        .filter(item ->
                                !"Honey".equalsIgnoreCase(
                                        item.getCategory()
                                )
                                &&
                                !"Light Honey".equalsIgnoreCase(
                                        item.getName()
                                )
                                &&
                                !"Dark Honey".equalsIgnoreCase(
                                        item.getName()
                                )
                        )
                        .toList()
        );

        /*
         * Ordena por categoria e nome.
         */

        items.sort(
                Comparator
                        .comparing(
                                InventoryItem::getCategory,
                                Comparator.nullsLast(
                                        String.CASE_INSENSITIVE_ORDER
                                )
                        )
                        .thenComparing(
                                InventoryItem::getName,
                                Comparator.nullsLast(
                                        String.CASE_INSENSITIVE_ORDER
                                )
                        )
        );

        /*
         * Cria o documento em memoria.
         */

        try (
                PDDocument document = new PDDocument();
                ByteArrayOutputStream output =
                        new ByteArrayOutputStream()
        ) {

            PDPage page = new PDPage(
                    new PDRectangle(
                            PAGE_WIDTH,
                            PAGE_HEIGHT
                    )
            );

            document.addPage(page);

            PDPageContentStream content =
                    new PDPageContentStream(
                            document,
                            page
                    );

            int pageNumber = 1;

            float y = PAGE_HEIGHT - MARGIN;

            /*
             * Cabecalho principal.
             */

            y = drawMainHeader(
                    document,
                    content,
                    y
            );

            y = drawTableHeader(content, y);

            /*
             * =================================================
             * INVENTORY ITEMS
             * =================================================
             */

            for (InventoryItem item : items) {

                /*
                 * Divide Notes em linhas.
                 */

                List<String> notesLines =
                        wrapText(
                                item.getNotes(),
                                NORMAL,
                                8,
                                W_NOTES
                        );

                /*
                 * Calcula a altura necessaria.
                 */

                float rowHeight = Math.max(
                        MIN_ROW_HEIGHT,
                        notesLines.size() * LINE_HEIGHT + 12
                );

                /*
                 * Se a linha nao couber,
                 * cria outra pagina.
                 */

                if (y - rowHeight < BOTTOM_LIMIT) {

                    drawFooter(content, pageNumber);
                    content.close();

                    pageNumber++;

                    page = new PDPage(
                            new PDRectangle(
                                    PAGE_WIDTH,
                                    PAGE_HEIGHT
                            )
                    );

                    document.addPage(page);

                    content = new PDPageContentStream(
                            document,
                            page
                    );

                    y = PAGE_HEIGHT - MARGIN;

                    y = drawSimpleHeader(
                            content,
                            y
                    );

                    y = drawTableHeader(
                            content,
                            y
                    );
                }

                /*
                 * Desenha o registro.
                 */

                drawInventoryRow(
                        content,
                        item,
                        notesLines,
                        y
                );

                y -= rowHeight;
            }

            /*
             * Lista vazia.
             */

            if (items.isEmpty()) {

                writeText(
                        content,
                        "No inventory items found.",
                        MARGIN + 10,
                        y - 15,
                        10,
                        false,
                        BROWN,
                        400
                );
            }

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
     * CABECALHO PRINCIPAL
     * =====================================================
     */

    private float drawMainHeader(
            PDDocument document,
            PDPageContentStream content,
            float y) throws IOException {

        /*
         * Carrega o logotipo existente.
         */

        try (
                InputStream logoStream =
                        InventoryPdfService.class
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

                float logoWidth = 70;

                float logoHeight =
                        logoWidth
                        * logo.getHeight()
                        / logo.getWidth();

                if (logoHeight > 70) {

                    logoHeight = 70;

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

        /*
         * Nome do negocio.
         */

        writeText(
                content,
                "MYSTIC RIVER HONEY",
                130,
                y - 20,
                18,
                true,
                BROWN,
                500
        );

        /*
         * Titulo do relatorio.
         */

        writeText(
                content,
                "INVENTORY LIST",
                130,
                y - 45,
                12,
                true,
                GOLD,
                500
        );

        y -= 95;

        /*
         * Data de emissao.
         */

        String date =
                LocalDate.now().format(
                        DateTimeFormatter.ofPattern(
                                "MM/dd/yyyy"
                        )
                );

        writeText(
                content,
                "Generated: " + date,
                MARGIN,
                y,
                9,
                false,
                BROWN,
                300
        );

        y -= 30;

        return y;
    }

    /*
     * =====================================================
     * CABECALHO DAS PAGINAS SEGUINTES
     * =====================================================
     */

    private float drawSimpleHeader(
            PDPageContentStream content,
            float y) throws IOException {

        writeText(
                content,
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
                content,
                "INVENTORY LIST",
                MARGIN,
                y,
                10,
                true,
                GOLD,
                500
        );

        y -= 35;

        return y;
    }

    /*
     * =====================================================
     * CABECALHO DA TABELA
     * =====================================================
     */

    private float drawTableHeader(
            PDPageContentStream content,
            float y) throws IOException {

        /*
         * Fundo creme.
         */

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

        /*
         * Titulos das cinco colunas.
         */

        writeText(
                content,
                "Item",
                X_ITEM,
                y,
                9,
                true,
                BROWN,
                W_ITEM
        );

        writeText(
                content,
                "Category",
                X_CATEGORY,
                y,
                9,
                true,
                BROWN,
                W_CATEGORY
        );

        writeText(
                content,
                "Quantity",
                X_QUANTITY,
                y,
                9,
                true,
                BROWN,
                W_QUANTITY
        );

        writeText(
                content,
                "Unit",
                X_UNIT,
                y,
                9,
                true,
                BROWN,
                W_UNIT
        );

        writeText(
                content,
                "Notes",
                X_NOTES,
                y,
                9,
                true,
                BROWN,
                W_NOTES
        );

        return y - 32;
    }

    /*
     * =====================================================
     * LINHA DO INVENTORY
     * =====================================================
     */

    private void drawInventoryRow(
            PDPageContentStream content,
            InventoryItem item,
            List<String> notesLines,
            float y) throws IOException {

        /*
         * ITEM
         */

        writeText(
                content,
                item.getName(),
                X_ITEM,
                y,
                8,
                false,
                BROWN,
                W_ITEM
        );

        /*
         * CATEGORY
         */

        writeText(
                content,
                item.getCategory(),
                X_CATEGORY,
                y,
                8,
                false,
                BROWN,
                W_CATEGORY
        );

        /*
         * QUANTITY
         */

        BigDecimal quantity = item.getQuantity();

        String quantityText =
                quantity == null
                        ? ""
                        : quantity.stripTrailingZeros()
                                .toPlainString();

        writeText(
                content,
                quantityText,
                X_QUANTITY,
                y,
                8,
                false,
                BROWN,
                W_QUANTITY
        );

        /*
         * UNIT
         */

        writeText(
                content,
                item.getUnit(),
                X_UNIT,
                y,
                8,
                false,
                BROWN,
                W_UNIT
        );

        /*
         * NOTES
         *
         * Escreve uma linha de cada vez.
         */

        float notesY = y;

        for (String line : notesLines) {

            writeText(
                    content,
                    line,
                    X_NOTES,
                    notesY,
                    8,
                    false,
                    BROWN,
                    W_NOTES
            );

            notesY -= LINE_HEIGHT;
        }

        /*
         * Linha divisoria.
         */

        content.setStrokingColor(
                0.90f,
                0.87f,
                0.83f
        );

        content.moveTo(
                MARGIN,
                notesY - 5
        );

        content.lineTo(
                PAGE_WIDTH - MARGIN,
                notesY - 5
        );

        content.stroke();
    }

    /*
     * =====================================================
     * QUEBRA DE TEXTO
     * =====================================================
     *
     * Divide Notes em varias linhas.
     *
     * Respeita a largura disponivel.
     */

    private List<String> wrapText(
            String value,
            PDType1Font font,
            int fontSize,
            float maxWidth) throws IOException {

        List<String> lines = new ArrayList<>();

        String text = safe(value);

        if (text.isBlank()) {
            return lines;
        }

        /*
         * Separa palavras.
         */

        String[] words = text.split("\\s+");

        StringBuilder currentLine =
                new StringBuilder();

        for (String word : words) {

            String candidate =
                    currentLine.length() == 0
                            ? word
                            : currentLine + " " + word;

            float width =
                    font.getStringWidth(candidate)
                    / 1000f
                    * fontSize;

            if (width <= maxWidth) {

                currentLine.setLength(0);
                currentLine.append(candidate);

            } else {

                if (currentLine.length() > 0) {

                    lines.add(
                            currentLine.toString()
                    );
                }

                currentLine.setLength(0);
                currentLine.append(word);
            }
        }

        if (currentLine.length() > 0) {

            lines.add(
                    currentLine.toString()
            );
        }

        return lines;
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
                "Mystic River Honey | Inventory List",
                MARGIN,
                30,
                8,
                false,
                BROWN,
                350
        );

        writeText(
                content,
                "Page " + pageNumber,
                PAGE_WIDTH - 90,
                30,
                8,
                false,
                BROWN,
                80
        );
    }

    /*
     * =====================================================
     * TEXTO SEGURO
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
     * LIMITAR TEXTO
     * =====================================================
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
                && font.getStringWidth(
                        text + suffix
                ) / 1000f * fontSize > maxWidth) {

            text = text.substring(
                    0,
                    text.length() - 1
            );
        }

        return text + suffix;
    }

    /*
     * =====================================================
     * ESCREVER TEXTO
     * =====================================================
     */

    private void writeText(
            PDPageContentStream content,
            String value,
            float x,
            float y,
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

        content.setFont(
                font,
                fontSize
        );

        content.newLineAtOffset(
                x,
                y
        );

        content.showText(text);

        content.endText();
    }
}