package br.com.forjaflow.shared.domain;

import org.junit.jupiter.api.Test;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

class CompanyLogoTest {
    @Test
    void storesValidatedLogoBytesAndReplacesLegacyAssetReference() throws Exception {
        Company company = new Company("Empresa", CompanySegment.IMPRESSAO_3D);
        byte[] image = pngImage();

        company.updateLogo(image, "image/png");

        assertArrayEquals(image, company.getLogoData());
        assertEquals("image/png", company.getLogoContentType());
        assertNull(company.getLogoAssetId());
    }

    @Test
    void rejectsUnsupportedContentTypeAndInvalidImageBytes() {
        Company company = new Company("Empresa", CompanySegment.IMPRESSAO_3D);

        assertThrows(IllegalArgumentException.class, () -> company.updateLogo(new byte[] {1}, "image/gif"));
        assertThrows(IllegalArgumentException.class, () -> company.updateLogo(new byte[] {1}, "image/png"));
    }

    private static byte[] pngImage() throws Exception {
        BufferedImage image = new BufferedImage(1, 1, BufferedImage.TYPE_INT_RGB);
        ByteArrayOutputStream output = new ByteArrayOutputStream();
        ImageIO.write(image, "png", output);
        return output.toByteArray();
    }
}
