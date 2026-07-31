package com.glutenfreemap.processor;

import net.sourceforge.tess4j.ITesseract;
import net.sourceforge.tess4j.TesseractException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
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
import java.io.InputStream;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class OcrServiceTest {
    @Mock private ITesseract tesseract;
    private OcrService service;

    @BeforeEach
    void setUp() { service = new OcrService(tesseract); }

    @Test
    @DisplayName("Escenario 1: imagen legible -> OCR devuelve el texto en una sola pasada")
    void extractsTextFromLegibleImage() throws Exception {
        when(tesseract.doOCR(any(BufferedImage.class))).thenReturn("Tortilla de patatas");
        assertThat(service.extractText(imageStream())).isEqualTo("Tortilla de patatas");
        verify(tesseract, times(1)).doOCR(any(BufferedImage.class));
    }

    @Test
    @DisplayName("Escenario 1 (variante): el texto extraido se recorta (trim)")
    void trimsExtractedText() throws Exception {
        when(tesseract.doOCR(any(BufferedImage.class))).thenReturn("  Ensalada Cesar  ");
        assertThat(service.extractText(imageStream())).isEqualTo("Ensalada Cesar");
    }

    @Test
    @DisplayName("Escenario 2: bajo contraste -> se binariza y se reintenta el OCR")
    void preprocessesLowQualityImageAndRetries() throws Exception {
        when(tesseract.doOCR(any(BufferedImage.class))).thenReturn("", "Pollo asado");
        assertThat(service.extractText(imageStream())).isEqualTo("Pollo asado");
        ArgumentCaptor<BufferedImage> captor = ArgumentCaptor.forClass(BufferedImage.class);
        verify(tesseract, times(2)).doOCR(captor.capture());
        List<BufferedImage> images = captor.getAllValues();
        assertThat(images.get(0).getWidth()).isEqualTo(40);
        assertThat(images.get(0).getHeight()).isEqualTo(30);
        assertThat(colors(images.get(0)).size()).isGreaterThan(2);
        assertThat(colors(images.get(1))).containsOnly(0xFF000000, 0xFFFFFFFF);
    }

    @Test
    @DisplayName("Escenario 2 (unit): preprocess produce una imagen binaria del mismo tamano")
    void preprocessProducesBinaryImage() {
        BufferedImage binary = service.preprocess(image());
        assertThat(binary.getWidth()).isEqualTo(40);
        assertThat(binary.getHeight()).isEqualTo(30);
        assertThat(colors(binary)).containsOnly(0xFF000000, 0xFFFFFFFF);
    }

    @Test
    @DisplayName("Escenario 3: imagen ilegible -> IllegalArgumentException tras reintento")
    void rejectsIllegibleImage() throws Exception {
        when(tesseract.doOCR(any(BufferedImage.class))).thenReturn("", "");
        assertThatThrownBy(() -> service.extractText(imageStream())).isInstanceOf(IllegalArgumentException.class).hasMessageContaining("legible");
        verify(tesseract, times(2)).doOCR(any(BufferedImage.class));
    }

    @Test
    @DisplayName("Escenario 3 (variante): bytes que no forman una imagen -> IllegalArgumentException")
    void rejectsInvalidImageBytes() {
        assertThatThrownBy(() -> service.extractText(new ByteArrayInputStream(new byte[]{1, 2, 3}))).isInstanceOf(IllegalArgumentException.class).hasMessageContaining("read");
        verifyNoInteractions(tesseract);
    }

    @Test
    @DisplayName("Escenario 3 (variante): el motor OCR falla -> IllegalStateException con causa")
    void wrapsOcrFailure() throws Exception {
        when(tesseract.doOCR(any(BufferedImage.class))).thenThrow(new TesseractException("tesslib error"));
        assertThatThrownBy(() -> service.extractText(imageStream())).isInstanceOf(IllegalStateException.class).hasMessageContaining("OCR failed").hasCauseInstanceOf(TesseractException.class);
    }

    private InputStream imageStream() throws Exception {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        ImageIO.write(image(), "png", out);
        return new ByteArrayInputStream(out.toByteArray());
    }

    private BufferedImage image() {
        BufferedImage img = new BufferedImage(40, 30, BufferedImage.TYPE_INT_RGB);
        for (int x = 0; x < 40; x++) for (int y = 0; y < 30; y++) { int gray = (x * 6) % 256; img.setRGB(x, y, new Color(gray, gray, gray).getRGB()); }
        Graphics2D g = img.createGraphics();
        g.setColor(Color.BLACK); g.drawString("MENU", 5, 15);
        g.dispose();
        return img;
    }

    private Set<Integer> colors(BufferedImage img) {
        Set<Integer> result = new HashSet<>();
        for (int y = 0; y < img.getHeight(); y++) for (int x = 0; x < img.getWidth(); x++) result.add(img.getRGB(x, y));
        return result;
    }
}
