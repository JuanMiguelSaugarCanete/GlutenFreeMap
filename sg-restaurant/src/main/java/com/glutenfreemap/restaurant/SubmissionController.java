package com.glutenfreemap.restaurant;

import jakarta.validation.Valid;
import org.springframework.http.*;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.security.core.Authentication;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import io.minio.*;
import io.minio.errors.ErrorResponseException;
import org.springframework.beans.factory.annotation.Value;
import java.io.InputStream;
import java.util.*;

@RestController
@RequestMapping("/api")
class SubmissionController {
    private final SubmissionRepository repository; private final MenuDishRepository dishes; private final KafkaTemplate<String, SubmissionCreatedEvent> kafka; private final MinioClient minio; private final String bucket;
    SubmissionController(SubmissionRepository repository, MenuDishRepository dishes, KafkaTemplate<String, SubmissionCreatedEvent> kafka, MinioClient minio, @Value("${minio.bucket}") String bucket) { this.repository=repository; this.dishes=dishes; this.kafka=kafka; this.minio=minio; this.bucket=bucket; }
    @PostMapping("/public/submissions") @ResponseStatus(HttpStatus.CREATED) @Transactional
    RestaurantSubmission create(@Valid @RequestBody CreateSubmissionRequest request) {
        RestaurantSubmission submission=repository.save(new RestaurantSubmission(request));
        kafka.send("restaurant-submission-created", submission.getId().toString(), new SubmissionCreatedEvent(submission.getId(), request.documentKey()));
        return submission;
    }
    @GetMapping("/public/restaurants") List<RestaurantSubmission> approved() { return repository.findByStatus(SubmissionStatus.APPROVED); }
    @PostMapping(value="/public/submissions/{id}/menu", consumes=MediaType.MULTIPART_FORM_DATA_VALUE) @ResponseStatus(HttpStatus.ACCEPTED) @Transactional
    void uploadMenu(@PathVariable("id") UUID id, @RequestParam("file") MultipartFile file) throws Exception {
        if (file.isEmpty() || file.getOriginalFilename()==null || !file.getOriginalFilename().toLowerCase(Locale.ROOT).endsWith(".docx")) throw new IllegalArgumentException("A non-empty .docx file is required");
        RestaurantSubmission submission=repository.findById(id).orElseThrow(() -> new NoSuchElementException("Submission not found"));
        if (submission.getStatus()!=SubmissionStatus.PENDING) throw new IllegalStateException("A menu can only be attached to a pending submission");
        ensureBucket(); String key="submissions/" + id + "/menu.docx";
        try (InputStream content=file.getInputStream()) { minio.putObject(PutObjectArgs.builder().bucket(bucket).object(key).stream(content, file.getSize(), -1).contentType("application/vnd.openxmlformats-officedocument.wordprocessingml.document").build()); }
        submission.attachDocument(key); kafka.send("restaurant-submission-created", id.toString(), new SubmissionCreatedEvent(id, key));
    }
    @GetMapping("/review/submissions") List<RestaurantSubmission> pending(@RequestParam(defaultValue="NEEDS_REVIEW") SubmissionStatus status) { return repository.findByStatusOrderByCreatedAtDesc(status); }
    @PostMapping("/review/submissions/{id}") @Transactional
    RestaurantSubmission review(@PathVariable("id") UUID id, @Valid @RequestBody ReviewRequest request, Authentication authentication) {
        RestaurantSubmission submission=repository.findById(id).orElseThrow(() -> new NoSuchElementException("Submission not found"));
        if (submission.getStatus()!=SubmissionStatus.NEEDS_REVIEW) throw new IllegalStateException("Submission is not ready for review");
        submission.review(request.approved()?SubmissionStatus.APPROVED:SubmissionStatus.REJECTED, authentication.getName(), request.comment()); return submission;
    }
    @KafkaListener(topics="restaurant-submission-processed", groupId="restaurant-service") @Transactional
    void processed(SubmissionProcessedEvent event) {
        repository.findById(event.submissionId()).ifPresent(submission -> submission.setStatus(event.success() ? SubmissionStatus.NEEDS_REVIEW : SubmissionStatus.FAILED));
    }
    @PostMapping("/internal/submissions/{id}/dishes") @Transactional
    void importDishes(@PathVariable("id") UUID id, @Valid @RequestBody ImportDishesRequest request) {
        RestaurantSubmission submission=repository.findById(id).orElseThrow(() -> new NoSuchElementException("Submission not found"));
        dishes.deleteBySubmission(submission); dishes.saveAll(request.dishes().stream().map(dish -> new MenuDish(submission, dish)).toList());
    }
    private void ensureBucket() throws Exception {
        if (!minio.bucketExists(BucketExistsArgs.builder().bucket(bucket).build())) minio.makeBucket(MakeBucketArgs.builder().bucket(bucket).build());
    }
}
