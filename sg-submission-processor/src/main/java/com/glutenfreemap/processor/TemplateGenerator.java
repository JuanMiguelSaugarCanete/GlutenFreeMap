package com.glutenfreemap.processor;

import org.apache.poi.xwpf.usermodel.*;
import java.io.FileOutputStream;
import java.nio.file.*;

public class TemplateGenerator {
    public static void main(String[] args) throws Exception {
        Path output = Path.of(args.length == 0 ? "plantilla-menu-sin-gluten.docx" : args[0]);
        Files.createDirectories(output.getParent() == null ? Path.of(".") : output.getParent());
        try (XWPFDocument document = new XWPFDocument(); FileOutputStream stream = new FileOutputStream(output.toFile())) {
            XWPFParagraph title = document.createParagraph(); title.setStyle("Title"); title.createRun().setText("Plantilla de menu sin gluten");
            document.createParagraph().createRun().setText("Complete una fila por plato. No cambie ni elimine los nombres de las columnas de la tabla.");
            String[] headers = {"Nombre del plato", "Descripcion", "Ingredientes", "Alergenos", "Contiene gluten", "Riesgo de contaminacion cruzada", "Observaciones"};
            XWPFTable table = document.createTable(4, headers.length);
            for (int i = 0; i < headers.length; i++) table.getRow(0).getCell(i).setText(headers[i]);
            table.getRow(1).getCell(4).setText("No"); table.getRow(1).getCell(5).setText("Indique si existe");
            document.write(stream);
        }
    }
}
