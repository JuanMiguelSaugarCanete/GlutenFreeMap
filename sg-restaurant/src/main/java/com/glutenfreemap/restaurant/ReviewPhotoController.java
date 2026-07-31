package com.glutenfreemap.restaurant;

import org.springframework.web.bind.annotation.*;
import java.util.*;

@RestController
@RequestMapping("/api/review")
class ReviewPhotoController {
    private final SubmissionRepository repository;
    private final SubmissionPhotoRepository photos;
    ReviewPhotoController(SubmissionRepository repository, SubmissionPhotoRepository photos) { this.repository=repository; this.photos=photos; }
    @GetMapping("/submissions/{id}/photos")
    List<PhotoView> submissionPhotos(@PathVariable("id") UUID id) {
        RestaurantSubmission submission = repository.findById(id).orElseThrow(() -> new NoSuchElementException("Submission not found"));
        return photos.findBySubmission(submission).stream().map(p -> new PhotoView(p.getId(), p.getObjectKey(), p.getObjectKey(), p.getContentType(), p.getSizeBytes())).toList();
    }
}
