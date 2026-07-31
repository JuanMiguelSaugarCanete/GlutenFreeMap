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
    private final SubmissionRepository repository; private final MenuDishRepository dishes; private final KafkaTemplate<String, SubmissionCreatedEvent> kafka; private final KafkaTemplate<String, SubmissionOcrEvent> kafkaOcr; private final MinioClient minio; private final String bucket; private final GeocodingService geocoding; private final PhotoService photos;
    SubmissionController(SubmissionRepository repository, MenuDishRepository dishes, KafkaTemplate<String, SubmissionCreatedEvent> kafka, KafkaTemplate<String, SubmissionOcrEvent> kafkaOcr, MinioClient minio, @Value("${minio.bucket}") String bucket, GeocodingService geocoding, PhotoService photos) { this.repository=repository; this.dishes=dishes; this.kafka=kafka; this.kafkaOcr=kafkaOcr; this.minio=minio; this.bucket=bucket; this.geocoding=geocoding; this.photos=photos; }
    @PostMapping("/public/submissions") @ResponseStatus(HttpStatus.CREATED) @Transactional
    RestaurantSubmission create(@Valid @RequestBody CreateSubmissionRequest request) {
        RestaurantSubmission submission=repository.save(new RestaurantSubmission(request));
        geocoding.geocode(submission.getAddress(), submission.getPostalCode(), submission.getLocality()).ifPresent(location -> { submission.setCoordinates(location.latitude(), location.longitude()); submission.setBoundingBox(location.bboxSouth(), location.bboxNorth(), location.bboxWest(), location.bboxEast()); repository.save(submission); });
        return submission;
    }
    @GetMapping("/public/restaurants") List<RestaurantSubmission> approved() { return repository.findByStatusAndDeactivatedFalse(SubmissionStatus.APPROVED); }
    @GetMapping("/public/restaurants/{id}/dishes") List<DishView> dishes(@PathVariable("id") UUID id) { return dishes.findBySubmissionId(id).stream().map(d -> new DishView(d.getName(), d.getDescription(), d.getIngredients(), d.getAllergens(), d.getContainsGluten(), d.getCrossContaminationRisk(), d.getObservations())).toList(); }
    private static final long MENU_MAX_BYTES=10L*1024*1024;
    private static final Set<String> MENU_EXTENSIONS=Set.of(".docx",".pdf",".png",".jpg",".jpeg");
    @PostMapping(value="/public/submissions/{id}/menu", consumes=MediaType.MULTIPART_FORM_DATA_VALUE) @ResponseStatus(HttpStatus.ACCEPTED) @Transactional
    void uploadMenu(@PathVariable("id") UUID id, @RequestParam("file") MultipartFile file) throws Exception {
        String name=file.getOriginalFilename(); String ext=name==null?"":name.lastIndexOf('.')>0?name.substring(name.lastIndexOf('.')).toLowerCase(Locale.ROOT):"";
        if (file.isEmpty() || !MENU_EXTENSIONS.contains(ext)) throw new IllegalArgumentException("A non-empty .docx, .pdf, .png or .jpg menu file is required");
        if (file.getSize()>MENU_MAX_BYTES) throw new IllegalArgumentException("Menu file must be at most 10MB (got: "+file.getSize()+" bytes)");
        RestaurantSubmission submission=repository.findById(id).orElseThrow(() -> new NoSuchElementException("Submission not found"));
        if (submission.getStatus()!=SubmissionStatus.PENDING) throw new IllegalStateException("A menu can only be attached to a pending submission");
        ensureBucket(); String key="submissions/" + id + "/menu" + ext;
        try (InputStream content=file.getInputStream()) { minio.putObject(PutObjectArgs.builder().bucket(bucket).object(key).stream(content, file.getSize(), -1).contentType(file.getContentType()!=null?file.getContentType():"application/octet-stream").build()); }
        submission.attachDocument(key); kafka.send("restaurant-submission-created", id.toString(), new SubmissionCreatedEvent(id, key));
    }
    @PostMapping(value="/public/submissions/{id}/ocr", consumes=MediaType.APPLICATION_JSON_VALUE) @ResponseStatus(HttpStatus.ACCEPTED) @Transactional
    void importOcr(@PathVariable("id") UUID id, @Valid @RequestBody OcrTextRequest request) {
        RestaurantSubmission submission=repository.findById(id).orElseThrow(() -> new NoSuchElementException("Submission not found"));
        if (submission.getStatus()!=SubmissionStatus.PENDING) throw new IllegalStateException("OCR text can only be attached to a pending submission");
        kafkaOcr.send("restaurant-submission-ocr", id.toString(), new SubmissionOcrEvent(id, request.text()));
    }
    @PostMapping(value="/public/submissions/{id}/photos", consumes=MediaType.MULTIPART_FORM_DATA_VALUE) @ResponseStatus(HttpStatus.CREATED) @Transactional
    List<PhotoView> uploadPhotos(@PathVariable("id") UUID id, @RequestParam(name="files", required=false) MultipartFile[] files) throws Exception { RestaurantSubmission submission=repository.findById(id).orElseThrow(() -> new NoSuchElementException("Submission not found")); if (submission.getStatus()!=SubmissionStatus.PENDING) throw new IllegalStateException("Photos can only be attached to a pending submission"); return photos.uploadPhotos(submission, files); }
    @GetMapping("/review/submissions") List<ReviewSubmissionView> pending(@RequestParam(name="status", defaultValue="NEEDS_REVIEW") SubmissionStatus status) {
        List<RestaurantSubmission> submissions=repository.findByStatusOrderByCreatedAtDesc(status);
        if (submissions.isEmpty()) return List.of();
        Map<UUID, List<MenuDish>> bySubmission=dishes.findBySubmissionIn(submissions).stream().collect(java.util.stream.Collectors.groupingBy(d -> d.getSubmission().getId()));
        return submissions.stream().map(s -> new ReviewSubmissionView(s.getId(), s.getName(), s.getCuisineType(), s.getAddress(), s.getPostalCode(), s.getLocality(), s.isFullyGlutenFree(), s.getStatus(), s.getCreatedAt(), bySubmission.getOrDefault(s.getId(), List.of()).stream().map(d -> new DishView(d.getName(), d.getDescription(), d.getIngredients(), d.getAllergens(), d.getContainsGluten(), d.getCrossContaminationRisk(), d.getObservations())).toList())).toList();
    }
    @PostMapping("/review/submissions/{id}") @Transactional
    RestaurantSubmission review(@PathVariable("id") UUID id, @Valid @RequestBody ReviewRequest request, jakarta.servlet.http.HttpServletRequest httpRequest) {
        RestaurantSubmission submission=repository.findById(id).orElseThrow(() -> new NoSuchElementException("Submission not found"));
        if (submission.getStatus()!=SubmissionStatus.NEEDS_REVIEW) throw new IllegalStateException("Submission is not ready for review");
        submission.review(request.approved()?SubmissionStatus.APPROVED:SubmissionStatus.REJECTED, reviewerFrom(httpRequest), request.comment()); return submission;
    }
    @DeleteMapping("/review/submissions/{id}") @Transactional
    ResponseEntity<Void> delete(@PathVariable("id") UUID id) {
        RestaurantSubmission submission=repository.findById(id).orElseThrow(() -> new NoSuchElementException("Submission not found"));
        if (submission.getStatus()!=SubmissionStatus.APPROVED) throw new IllegalStateException("Only approved submissions can be deleted");
        if (submission.getDocumentKey()!=null) { try { minio.removeObject(RemoveObjectArgs.builder().bucket(bucket).object(submission.getDocumentKey()).build()); } catch (Exception ignored) {} }
        dishes.deleteBySubmission(submission);
        repository.delete(submission);
        return ResponseEntity.noContent().build();
    }
    private String reviewerFrom(jakarta.servlet.http.HttpServletRequest request) {
        String auth=request.getHeader("Authorization");
        if (auth==null || !auth.startsWith("Bearer ")) throw new IllegalStateException("Missing bearer token");
        String[] parts=auth.substring(7).split("\\.");
        if (parts.length<2) throw new IllegalStateException("Malformed bearer token");
        try {
            String payload=new String(java.util.Base64.getUrlDecoder().decode(parts[1]), java.nio.charset.StandardCharsets.UTF_8);
            com.fasterxml.jackson.databind.JsonNode node=new com.fasterxml.jackson.databind.ObjectMapper().readTree(payload);
            return node.path("preferred_username").asText(node.path("sub").asText("unknown"));
        } catch (Exception e) { throw new IllegalStateException("Cannot extract reviewer from token", e); }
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
