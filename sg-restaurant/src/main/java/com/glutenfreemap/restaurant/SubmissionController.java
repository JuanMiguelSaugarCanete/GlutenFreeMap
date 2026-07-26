package com.glutenfreemap.restaurant;

import jakarta.validation.Valid;
import org.springframework.http.*;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.security.core.Authentication;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;
import java.util.*;

@RestController
@RequestMapping("/api")
class SubmissionController {
    private final SubmissionRepository repository; private final KafkaTemplate<String, SubmissionCreatedEvent> kafka;
    SubmissionController(SubmissionRepository repository, KafkaTemplate<String, SubmissionCreatedEvent> kafka) { this.repository=repository; this.kafka=kafka; }
    @PostMapping("/public/submissions") @ResponseStatus(HttpStatus.CREATED) @Transactional
    RestaurantSubmission create(@Valid @RequestBody CreateSubmissionRequest request) {
        RestaurantSubmission submission=repository.save(new RestaurantSubmission(request));
        kafka.send("restaurant-submission-created", submission.getId().toString(), new SubmissionCreatedEvent(submission.getId(), request.documentKey()));
        return submission;
    }
    @GetMapping("/public/restaurants") List<RestaurantSubmission> approved() { return repository.findByStatus(SubmissionStatus.APPROVED); }
    @GetMapping("/review/submissions") List<RestaurantSubmission> pending(@RequestParam(defaultValue="NEEDS_REVIEW") SubmissionStatus status) { return repository.findByStatusOrderByCreatedAtDesc(status); }
    @PostMapping("/review/submissions/{id}") @Transactional
    RestaurantSubmission review(@PathVariable UUID id, @Valid @RequestBody ReviewRequest request, Authentication authentication) {
        RestaurantSubmission submission=repository.findById(id).orElseThrow(() -> new NoSuchElementException("Submission not found"));
        if (submission.getStatus()!=SubmissionStatus.NEEDS_REVIEW) throw new IllegalStateException("Submission is not ready for review");
        submission.review(request.approved()?SubmissionStatus.APPROVED:SubmissionStatus.REJECTED, authentication.getName(), request.comment()); return submission;
    }
    @KafkaListener(topics="restaurant-submission-processed", groupId="restaurant-service") @Transactional
    void processed(SubmissionProcessedEvent event) {
        repository.findById(event.submissionId()).ifPresent(submission -> submission.setStatus(event.success() ? SubmissionStatus.NEEDS_REVIEW : SubmissionStatus.FAILED));
    }
}
