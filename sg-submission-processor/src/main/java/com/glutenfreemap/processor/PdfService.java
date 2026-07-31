package com.glutenfreemap.processor;

import org.apache.pdfbox.Loader;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.rendering.PDFRenderer;
import org.apache.pdfbox.text.PDFTextStripper;
import org.springframework.stereotype.Component;
import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.*;
import java.util.ArrayList;
import java.util.List;

@Component
class PdfService {
    private static final int OCR_DPI = 300; private static final int MIN_TEXT_LENGTH = 10;
    private final OcrService ocr;
    PdfService(OcrService ocr) { this.ocr = ocr; }
    String extractText(InputStream pdf) throws IOException { try (PDDocument document = Loader.loadPDF(pdf.readAllBytes())) { String text = new PDFTextStripper().getText(document); return text != null && text.strip().length() >= MIN_TEXT_LENGTH ? text : ocrPages(document); } }
    private String ocrPages(PDDocument document) throws IOException { PDFRenderer renderer = new PDFRenderer(document); List<String> texts = new ArrayList<>(); for (int page = 0; page < document.getNumberOfPages(); page++) texts.add(ocr.extractText(toPng(renderer.renderImageWithDPI(page, OCR_DPI)))); return String.join("\n", texts); }
    private InputStream toPng(BufferedImage image) throws IOException { ByteArrayOutputStream bytes = new ByteArrayOutputStream(); ImageIO.write(image, "png", bytes); return new ByteArrayInputStream(bytes.toByteArray()); }
}
