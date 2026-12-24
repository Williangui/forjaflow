package br.com.forjaflow.quotes.application;

import br.com.forjaflow.quotes.domain.Quote;
import br.com.forjaflow.quotes.domain.QuoteItem;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDPage;
import org.apache.pdfbox.pdmodel.PDPageContentStream;
import org.apache.pdfbox.pdmodel.common.PDRectangle;
import org.apache.pdfbox.pdmodel.graphics.image.PDImageXObject;
import org.apache.pdfbox.pdmodel.font.PDType1Font;
import org.apache.pdfbox.pdmodel.font.Standard14Fonts;
import org.apache.pdfbox.pdmodel.graphics.image.LosslessFactory;
import org.springframework.stereotype.Component;

import java.awt.Color;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.math.BigDecimal;
import java.text.NumberFormat;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import javax.imageio.ImageIO;

@Component
public class QuoteReportGenerator {
    private static final float LEFT = 46;
    private static final float RIGHT = 549;
    private static final Color INK = new Color(34, 47, 59);
    private static final Color MUTED = new Color(111, 124, 135);
    private static final Color ACCENT = new Color(231, 122, 59);
    private static final Color LIGHT = new Color(247, 249, 251);
    private static final PDType1Font REGULAR = new PDType1Font(Standard14Fonts.FontName.HELVETICA);
    private static final PDType1Font BOLD = new PDType1Font(Standard14Fonts.FontName.HELVETICA_BOLD);
    private static final NumberFormat CURRENCY = NumberFormat.getCurrencyInstance(Locale.forLanguageTag("pt-BR"));
    private static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("dd/MM/yyyy");

    public byte[] generate(Quote quote, byte[] logo) throws IOException {
        try (PDDocument document = new PDDocument(); ByteArrayOutputStream output = new ByteArrayOutputStream()) {
            Page page = newPage(document, quote, logo, true);
            drawQuoteHeader(page.stream(), quote, logo, document);
            drawItemsHeader(page.stream(), page.y());
            float y = page.y() - 25;
            for (QuoteItem item : quote.getItems()) {
                if (y < 105) {
                    page.stream().close();
                    page = newPage(document, quote, null, false);
                    drawText(page.stream(), LEFT, page.y(), "Itens do orçamento · " + quote.getQuoteNumber(), BOLD, 12, INK);
                    drawItemsHeader(page.stream(), page.y() - 19);
                    y = page.y() - 44;
                }
                drawItemRow(page.stream(), item, y);
                y -= 28;
            }
            y -= 9;
            drawText(page.stream(), 380, y, "TOTAL", BOLD, 10, MUTED);
            drawText(page.stream(), 455, y, currency(quote.getTotal()), BOLD, 15, ACCENT);
            y -= 34;
            if (y < 160) {
                page.stream().close();
                page = newPage(document, quote, null, false);
                y = page.y();
            }
            drawText(page.stream(), LEFT, y, "Condições de pagamento", BOLD, 11, INK);
            y -= 18;
            List<String> conditions = wrap(quote.getPaymentConditions() == null || quote.getPaymentConditions().isBlank()
                    ? "Condições de pagamento a combinar." : quote.getPaymentConditions(), 92);
            for (String line : conditions) {
                drawText(page.stream(), LEFT, y, line, REGULAR, 9, MUTED);
                y -= 13;
                if (y < 92) {
                    page.stream().close();
                    page = newPage(document, quote, null, false);
                    y = page.y();
                }
            }
            y -= 9;
            drawText(page.stream(), LEFT, y, "Prazo máximo de entrega: " + quote.getDeliveryDays()
                    + " dias após a aprovação do orçamento.", BOLD, 9, INK);
            y -= 14;
            drawText(page.stream(), LEFT, y, "Orçamento válido até: " + formatDate(quote.getValidUntil()), REGULAR, 9, MUTED);
            drawFooter(page.stream(), quote);
            page.stream().close();
            document.save(output);
            return output.toByteArray();
        }
    }

    private static Page newPage(PDDocument document, Quote quote, byte[] logo, boolean header) {
        PDPage page = new PDPage(PDRectangle.A4);
        document.addPage(page);
        try {
            PDPageContentStream stream = new PDPageContentStream(document, page);
            stream.setNonStrokingColor(ACCENT);
            stream.addRect(0, 824, 595, 18);
            stream.fill();
            if (!header) drawText(stream, LEFT, 793, quote.getCompanyName(), BOLD, 11, INK);
            return new Page(stream, header ? 636 : 766);
        } catch (IOException exception) {
            throw new IllegalStateException("Não foi possível compor a página do orçamento.", exception);
        }
    }

    private static void drawQuoteHeader(PDPageContentStream stream, Quote quote, byte[] logo, PDDocument document)
            throws IOException {
        drawText(stream, LEFT, 789, "Orçamento", BOLD, 24, INK);
        drawText(stream, LEFT, 769, "Proposta comercial", REGULAR, 10, MUTED);
        drawText(stream, LEFT, 731, quote.getCompanyName(), BOLD, 15, INK);
        float rightText = 392;
        if (logo != null && logo.length > 0) {
            BufferedImage decoded = ImageIO.read(new ByteArrayInputStream(logo));
            if (decoded == null) {
                throw new IOException("A logo deve estar em formato PNG ou JPG.");
            }
            PDImageXObject image = LosslessFactory.createFromImage(document, decoded);
            float scale = Math.min(115f / image.getWidth(), 50f / image.getHeight());
            stream.drawImage(image, 434, 745, image.getWidth() * scale, image.getHeight() * scale);
            rightText = 320;
        }
        drawText(stream, rightText, 735, "ORÇAMENTO Nº", BOLD, 8, MUTED);
        drawText(stream, rightText, 717, quote.getQuoteNumber(), BOLD, 14, ACCENT);
        drawText(stream, rightText, 691, "DATA  " + formatDate(quote.getCreatedAt()
                .atZone(ZoneId.systemDefault()).toLocalDate()), REGULAR, 9, MUTED);
        drawText(stream, LEFT, 695, "CLIENTE", BOLD, 8, MUTED);
        drawText(stream, LEFT, 678, quote.getCustomerName(), BOLD, 12, INK);
    }

    private static void drawItemsHeader(PDPageContentStream stream, float y) throws IOException {
        stream.setNonStrokingColor(LIGHT);
        stream.addRect(LEFT, y - 7, RIGHT - LEFT, 23);
        stream.fill();
        drawText(stream, LEFT + 8, y, "DESCRIÇÃO", BOLD, 8, MUTED);
        drawText(stream, 350, y, "QTD.", BOLD, 8, MUTED);
        drawText(stream, 403, y, "VALOR UNIT.", BOLD, 8, MUTED);
        drawText(stream, 487, y, "TOTAL", BOLD, 8, MUTED);
    }

    private static void drawItemRow(PDPageContentStream stream, QuoteItem item, float y) throws IOException {
        drawText(stream, LEFT + 8, y, fit(item.getDescription(), REGULAR, 9, 255), REGULAR, 9, INK);
        drawText(stream, 353, y, Integer.toString(item.getQuantity()), REGULAR, 9, INK);
        drawText(stream, 403, y, currency(item.getUnitPrice()), REGULAR, 9, INK);
        drawText(stream, 487, y, currency(item.getTotal()), BOLD, 9, INK);
        stream.setStrokingColor(new Color(232, 236, 239));
        stream.moveTo(LEFT, y - 9);
        stream.lineTo(RIGHT, y - 9);
        stream.stroke();
    }

    private static void drawFooter(PDPageContentStream stream, Quote quote) throws IOException {
        stream.setStrokingColor(new Color(232, 236, 239));
        stream.moveTo(LEFT, 53);
        stream.lineTo(RIGHT, 53);
        stream.stroke();
        List<String> contacts = new ArrayList<>();
        if (quote.getCompanyWhatsapp() != null && !quote.getCompanyWhatsapp().isBlank()) contacts.add("WhatsApp: " + quote.getCompanyWhatsapp());
        if (quote.getCompanyEmail() != null && !quote.getCompanyEmail().isBlank()) contacts.add("E-mail: " + quote.getCompanyEmail());
        if (quote.getCompanyInstagram() != null && !quote.getCompanyInstagram().isBlank()) contacts.add("Instagram: " + quote.getCompanyInstagram());
        drawText(stream, LEFT, 36, fit(quote.getCompanyName() + "  ·  " + String.join("  ·  ", contacts), REGULAR, 8, RIGHT - LEFT),
                REGULAR, 8, MUTED);
    }

    private static void drawText(PDPageContentStream stream, float x, float y, String text,
                                 PDType1Font font, int size, Color color) throws IOException {
        stream.beginText();
        stream.setFont(font, size);
        stream.setNonStrokingColor(color);
        stream.newLineAtOffset(x, y);
        stream.showText(text == null ? "" : text);
        stream.endText();
    }

    private static String fit(String text, PDType1Font font, int size, float width) throws IOException {
        String result = text == null ? "" : text;
        while (!result.isEmpty() && font.getStringWidth(result) / 1000f * size > width) {
            result = result.substring(0, result.length() - 1);
        }
        return result;
    }

    private static List<String> wrap(String text, int limit) {
        List<String> lines = new ArrayList<>();
        StringBuilder line = new StringBuilder();
        for (String word : text.replace('\n', ' ').split("\\s+")) {
            if (line.length() > 0 && line.length() + word.length() + 1 > limit) {
                lines.add(line.toString());
                line.setLength(0);
            }
            if (line.length() > 0) line.append(' ');
            line.append(word);
        }
        if (line.length() > 0) lines.add(line.toString());
        return lines.isEmpty() ? List.of("") : lines;
    }

    private static String currency(BigDecimal amount) {
        return CURRENCY.format(amount);
    }

    private static String formatDate(java.time.LocalDate date) {
        return DATE.format(date);
    }

    private record Page(PDPageContentStream stream, float y) {
    }
}
