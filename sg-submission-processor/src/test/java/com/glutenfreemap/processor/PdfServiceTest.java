package com.glutenfreemap.processor;

import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDPage;
import org.apache.pdfbox.pdmodel.PDPageContentStream;
import org.apache.pdfbox.pdmodel.font.PDType1Font;
import org.apache.pdfbox.pdmodel.font.Standard14Fonts;
import org.apache.pdfbox.pdmodel.graphics.image.PDImageXObject;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import javax.imageio.ImageIO;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class PdfServiceTest {
    @Mock private OcrService ocr;
    private PdfService service;

    @BeforeEach
    void setUp() { service = new PdfService(ocr); }

    @Test
    @DisplayName("Escenario 1: PDF con texto nativo devuelve el texto extraído sin invocar OCR")
    void extractsNativeTextWithoutOcr() throws Exception {
        assertThat(service.extractText(textPdf("Chicken burger gluten free"))).contains("Chicken burger gluten free");
        verify(ocr, never()).extractText(any());
    }

    @Test
    @DisplayName("Escenario 2: PDF escaneado renderiza cada página e invoca OCR por página concatenando el resultado")
    void ocrsEveryScannedPage() throws Exception {
        when(ocr.extractText(any(InputStream.class))).thenReturn("primera", "segunda");
        assertThat(service.extractText(scannedPdf(2))).isEqualTo("primera\nsegunda");
        verify(ocr, times(2)).extractText(any(InputStream.class));
    }

    @Test
    @DisplayName("Escenario 2 (variante): texto nativo demasiado corto también deriva a OCR")
    void fallsBackToOcrWhenNativeTextIsTooShort() throws Exception {
        when(ocr.extractText(any(InputStream.class))).thenReturn("ocr");
        assertThat(service.extractText(textPdf("Menu"))).isEqualTo("ocr");
        verify(ocr, times(1)).extractText(any(InputStream.class));
    }

    @Test
    @DisplayName("Escenario 3: PDF corrupto lanza IOException")
    void rejectsCorruptPdf() {
        assertThatThrownBy(() -> service.extractText(new ByteArrayInputStream("esto no es un pdf".getBytes()))).isInstanceOf(IOException.class);
        verify(ocr, never()).extractText(any());
    }

    private InputStream textPdf(String text) throws Exception {
        try (PDDocument document = new PDDocument(); ByteArrayOutputStream bytes = new ByteArrayOutputStream()) {
            PDPage page = new PDPage(); document.addPage(page);
            try (PDPageContentStream cs = new PDPageContentStream(document, page)) { cs.beginText(); cs.setFont(new PDType1Font(Standard14Fonts.FontName.HELVETICA), 12); cs.newLineAtOffset(72, 700); cs.showText(text); cs.endText(); }
            document.save(bytes);
            return new ByteArrayInputStream(bytes.toByteArray());
        }
    }

    private InputStream scannedPdf(int pages) throws Exception {
        try (PDDocument document = new PDDocument(); ByteArrayOutputStream bytes = new ByteArrayOutputStream()) {
            BufferedImage image = new BufferedImage(100, 100, BufferedImage.TYPE_INT_RGB);
            Graphics2D g = image.createGraphics(); g.setColor(Color.WHITE); g.fillRect(0, 0, 100, 100); g.dispose();
            ByteArrayOutputStream png = new ByteArrayOutputStream(); ImageIO.write(image, "png", png);
            for (int i = 0; i < pages; i++) { PDPage page = new PDPage(); document.addPage(page); PDImageXObject img = PDImageXObject.createFromByteArray(document, png.toByteArray(), "page" + i); try (PDPageContentStream cs = new PDPageContentStream(document, page)) { cs.drawImage(img, 0, 0, 100, 100); } }
            document.save(bytes);
            return new ByteArrayInputStream(bytes.toByteArray());
        }
    }
}
