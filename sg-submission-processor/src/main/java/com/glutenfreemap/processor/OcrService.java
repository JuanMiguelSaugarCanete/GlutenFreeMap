package com.glutenfreemap.processor;

import net.sourceforge.tess4j.ITesseract;
import net.sourceforge.tess4j.TesseractException;
import org.springframework.stereotype.Component;
import javax.imageio.ImageIO;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.io.InputStream;

@Component
class OcrService {
    private final ITesseract tesseract;
    OcrService(ITesseract tesseract) { this.tesseract = tesseract; }
    String extractText(InputStream image) {
        BufferedImage original = read(image);
        String text = ocr(original);
        if (isBlank(text)) text = ocr(preprocess(original));
        if (isBlank(text)) throw new IllegalArgumentException("Menu image is not legible");
        return text.trim();
    }
    BufferedImage preprocess(BufferedImage image) {
        BufferedImage gray = new BufferedImage(image.getWidth(), image.getHeight(), BufferedImage.TYPE_BYTE_GRAY);
        Graphics2D g = gray.createGraphics(); g.drawImage(image, 0, 0, null); g.dispose();
        BufferedImage binary = new BufferedImage(gray.getWidth(), gray.getHeight(), BufferedImage.TYPE_INT_RGB);
        for (int y = 0; y < gray.getHeight(); y++) for (int x = 0; x < gray.getWidth(); x++) binary.setRGB(x, y, new Color(gray.getRGB(x, y)).getRed() < 128 ? 0xFF000000 : 0xFFFFFFFF);
        return binary;
    }
    private BufferedImage read(InputStream image) { try { BufferedImage original = ImageIO.read(image); if (original == null) throw new IllegalArgumentException("Image cannot be read"); return original; } catch (IOException e) { throw new IllegalStateException("Image read failed", e); } }
    private String ocr(BufferedImage image) { try { return tesseract.doOCR(image); } catch (TesseractException e) { throw new IllegalStateException("OCR failed", e); } }
    private boolean isBlank(String text) { return text == null || text.isBlank(); }
}
