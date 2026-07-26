package com.glutenfreemap.processor;

import io.minio.*;
import org.apache.poi.xwpf.usermodel.*;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import java.io.InputStream;
import java.util.*;

@Component
class SubmissionProcessor {
    private static final List<String> HEADERS=List.of("Nombre del plato", "Descripcion", "Ingredientes", "Alergenos", "Contiene gluten", "Riesgo de contaminacion cruzada", "Observaciones");
    private final KafkaTemplate<String, SubmissionProcessedEvent> kafka; private final MinioClient minio; private final String bucket; private final RestClient restaurant;
    SubmissionProcessor(KafkaTemplate<String, SubmissionProcessedEvent> kafka, MinioClient minio, @Value("${minio.bucket}") String bucket, @Value("${restaurant-service.url}") String restaurantUrl) { this.kafka=kafka; this.minio=minio; this.bucket=bucket; restaurant=RestClient.create(restaurantUrl); }
    @KafkaListener(topics="restaurant-submission-created", groupId="submission-processor")
    void process(SubmissionCreatedEvent event) {
        if (event.documentKey()==null || event.documentKey().isBlank()) { complete(event, true, "No menu document supplied"); return; }
        try (InputStream document=minio.getObject(GetObjectArgs.builder().bucket(bucket).object(event.documentKey()).build())) {
            List<DishRequest> dishes=readDishes(document);
            restaurant.post().uri("/api/internal/submissions/{id}/dishes", event.submissionId()).body(new ImportDishesRequest(dishes)).retrieve().toBodilessEntity();
            complete(event, true, dishes.size() + " dishes imported");
        } catch (Exception exception) { complete(event, false, "Menu processing failed: " + exception.getMessage()); }
    }
    private List<DishRequest> readDishes(InputStream document) throws Exception {
        try (XWPFDocument word=new XWPFDocument(document)) {
            XWPFTable table=word.getTables().stream().filter(this::hasExpectedHeaders).findFirst().orElseThrow(() -> new IllegalArgumentException("The document does not contain the required menu table"));
            List<DishRequest> dishes=new ArrayList<>();
            for (int row=1; row<table.getNumberOfRows(); row++) { List<String> cells=table.getRow(row).getTableCells().stream().map(XWPFTableCell::getText).map(String::trim).toList(); if (!cells.isEmpty() && !cells.getFirst().isBlank()) dishes.add(new DishRequest(cell(cells,0),cell(cells,1),cell(cells,2),cell(cells,3),cell(cells,4),cell(cells,5),cell(cells,6))); }
            return dishes;
        }
    }
    private boolean hasExpectedHeaders(XWPFTable table) { return table.getNumberOfRows()>0 && table.getRow(0).getTableCells().stream().map(XWPFTableCell::getText).map(String::trim).toList().equals(HEADERS); }
    private String cell(List<String> cells, int index) { return index<cells.size()?cells.get(index):""; }
    private void complete(SubmissionCreatedEvent event, boolean success, String message) { kafka.send("restaurant-submission-processed", event.submissionId().toString(), new SubmissionProcessedEvent(event.submissionId(), success, message)); }
}
record SubmissionCreatedEvent(UUID submissionId, String documentKey) {}
record SubmissionProcessedEvent(UUID submissionId, boolean success, String message) {}
record DishRequest(String name, String description, String ingredients, String allergens, String containsGluten, String crossContaminationRisk, String observations) {}
record ImportDishesRequest(List<DishRequest> dishes) {}
