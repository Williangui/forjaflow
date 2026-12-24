package br.com.forjaflow.quotes.application;

import br.com.forjaflow.quotes.domain.Quote;
import org.apache.pdfbox.Loader;
import org.apache.pdfbox.rendering.PDFRenderer;
import org.apache.pdfbox.pdmodel.graphics.image.PDImageXObject;
import org.apache.pdfbox.text.PDFTextStripper;
import org.junit.jupiter.api.Test;

import javax.imageio.ImageIO;
import java.awt.Color;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.math.BigDecimal;
import java.time.LocalDate;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class QuoteReportGeneratorTest {
    private final QuoteReportGenerator reports = new QuoteReportGenerator();

    @Test
    void embedsCompanyLogoInTheGeneratedPdf() throws IOException {
        PersistableQuote quote = quote();
        ByteArrayOutputStream image = new ByteArrayOutputStream();
        BufferedImage logo = new BufferedImage(400, 100, BufferedImage.TYPE_INT_RGB);
        for (int y = 0; y < logo.getHeight(); y++) {
            for (int x = 0; x < logo.getWidth(); x++) logo.setRGB(x, y, Color.RED.getRGB());
        }
        ImageIO.write(logo, "png", image);

        byte[] report = reports.generate(quote, image.toByteArray());

        try (var document = Loader.loadPDF(report)) {
            var xObjects = document.getPage(0).getResources().getXObjectNames();
            assertThat(xObjects).anySatisfy(name ->
                    assertThat(document.getPage(0).getResources().getXObject(name))
                            .isInstanceOf(PDImageXObject.class));
            String text = new PDFTextStripper().getText(document);
            assertThat(text).doesNotContain("+55 11 99999-1234")
                    .contains("7 dias após a aprovação do orçamento")
                    .contains("Orçamento válido até:");
            BufferedImage rendered = new PDFRenderer(document).renderImage(0);
            assertThat(countRedPixels(rendered, 430, 35, 560, 110)).isGreaterThan(2_500);
        }
    }

    @Test
    void rejectsUnsupportedLogoContentClearly() {
        assertThatThrownBy(() -> reports.generate(quote(), "<svg/>".getBytes()))
                .isInstanceOf(IOException.class)
                .hasMessage("A logo deve estar em formato PNG ou JPG.");
    }

    private static PersistableQuote quote() {
        PersistableQuote quote = new PersistableQuote();
        quote.addItem("Produto", 1, BigDecimal.TEN, null);
        quote.stampCreatedAt();
        return quote;
    }

    private static long countRedPixels(BufferedImage image, int minX, int minY, int maxX, int maxY) {
        long count = 0;
        for (int y = minY; y < Math.min(maxY, image.getHeight()); y++) {
            for (int x = minX; x < Math.min(maxX, image.getWidth()); x++) {
                Color pixel = new Color(image.getRGB(x, y));
                if (pixel.getRed() > 200 && pixel.getGreen() < 80 && pixel.getBlue() < 80) count++;
            }
        }
        return count;
    }

    private static class PersistableQuote extends Quote {
        private PersistableQuote() {
            super("0001", "Cliente", "+55 11 99999-1234", LocalDate.now().plusDays(7),
                    LocalDate.now().plusDays(14), "Empresa", null, null, null, null, null);
        }

        private void stampCreatedAt() {
            setCreatedAt();
        }
    }
}
