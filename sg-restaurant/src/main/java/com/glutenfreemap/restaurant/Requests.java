package com.glutenfreemap.restaurant;
import jakarta.validation.constraints.NotBlank;
import java.util.UUID;

record CreateSubmissionRequest(@NotBlank String name, @NotBlank String cuisineType, @NotBlank String address, @NotBlank String postalCode, @NotBlank String locality, boolean fullyGlutenFree, String documentKey) {}
record ReviewRequest(boolean approved, String comment) {}
record SubmissionCreatedEvent(UUID submissionId, String documentKey) {}
record SubmissionProcessedEvent(UUID submissionId, boolean success, String message) {}
