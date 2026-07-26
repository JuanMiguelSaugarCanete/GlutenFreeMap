package com.glutenfreemap.processor;

import org.apache.poi.xwpf.usermodel.*;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;
import java.io.InputStream;
import java.util.*;

@Component
class SubmissionProcessor {
    private static final List<String> HEADERS=List.of("Nombre del plato", "Descripcion", "Ingredientes", "Alergenos", "Contiene gluten", "Riesgo de contaminacion cruzada", "Observaciones");
    private final KafkaTemplate<String, SubmissionProcessedEvent> kafka;
    SubmissionProcessor(KafkaTemplate<String, SubmissionProcessedEvent> kafka) { this.kafka=kafka; }
    @KafkaListener(topics="restaurant-submission-created", groupId="submission-processor")
    void process(SubmissionCreatedEvent event) {
        if (event.documentKey()==null || event.documentKey().isBlank()) { complete(event, true, "No menu document supplied"); return; }
        // Downloading from MinIO and persisting the extracted dishes is the next integration point.
        complete(event, false, "MinIO document download is not implemented yet");
    }
    private void complete(SubmissionCreatedEvent event, boolean success, String message) { kafka.send("restaurant-submission-processed", event.submissionId().toString(), new SubmissionProcessedEvent(event.submissionId(), success, message)); }
    boolean isValidTemplate(InputStream document) throws Exception {
        try (XWPFDocument word=new XWPFDocument(document)) {
            return word.getTables().stream().anyMatch(table -> table.getNumberOfRows()>0 && table.getRow(0).getTableCells().stream().map(XWPFTableCell::getText).map(String::trim).toList().equals(HEADERS));
        }
    }
}
record SubmissionCreatedEvent(UUID submissionId, String documentKey) {}
record SubmissionProcessedEvent(UUID submissionId, boolean success, String message) {}
