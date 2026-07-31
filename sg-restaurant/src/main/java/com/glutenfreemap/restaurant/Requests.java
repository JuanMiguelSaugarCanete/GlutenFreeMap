package com.glutenfreemap.restaurant;
import jakarta.validation.constraints.NotBlank;
import java.time.Instant;
import java.util.UUID;
import java.util.List;

record CreateSubmissionRequest(@NotBlank String name, @NotBlank String cuisineType, @NotBlank String address, @NotBlank String postalCode, @NotBlank String locality, boolean fullyGlutenFree, String documentKey) {}
record ReviewRequest(boolean approved, String comment) {}
record OcrTextRequest(@NotBlank String text) {}
record SubmissionOcrEvent(UUID submissionId, String text) {}
record SubmissionCreatedEvent(UUID submissionId, String documentKey) {}
record SubmissionProcessedEvent(UUID submissionId, boolean success, String message) {}
record DishRequest(@NotBlank String name, String description, String ingredients, String allergens, String containsGluten, String crossContaminationRisk, String observations) {}
record ImportDishesRequest(List<DishRequest> dishes) {}
record DishView(String name, String description, String ingredients, String allergens, String containsGluten, String crossContaminationRisk, String observations) {}
record ReviewSubmissionView(UUID id, String name, String cuisineType, String address, String postalCode, String locality, boolean fullyGlutenFree, SubmissionStatus status, Instant createdAt, List<DishView> dishes) {}
record CreateReportRequest(@NotBlank String reason, String comment) {}
record ReportView(UUID id, UUID submissionId, String restaurantName, String reason, String comment, ReportStatus status, Instant createdAt) {}
record ResolveReportRequest(boolean approved, String comment) {}
record PhotoView(Long id, String objectKey, String url, String contentType, long sizeBytes) {}
