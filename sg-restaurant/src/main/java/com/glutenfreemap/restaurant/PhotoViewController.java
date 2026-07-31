package com.glutenfreemap.restaurant;

import io.minio.GetObjectArgs;
import io.minio.MinioClient;
import io.minio.errors.ErrorResponseException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.*;
import org.springframework.web.bind.annotation.*;
import java.util.*;

@RestController
@RequestMapping("/api/public")
class PhotoViewController {
    static final String NO_SUCH_KEY = "NoSuchKey";
    private final SubmissionRepository repository;
    private final SubmissionPhotoRepository photos;
    private final MinioClient minio;
    private final String bucket;
    PhotoViewController(SubmissionRepository repository, SubmissionPhotoRepository photos, MinioClient minio, @Value("${minio.bucket}") String bucket) { this.repository=repository; this.photos=photos; this.minio=minio; this.bucket=bucket; }
    @GetMapping("/restaurants/{id}/photos")
    List<PhotoView> restaurantPhotos(@PathVariable("id") UUID id) {
        RestaurantSubmission submission = repository.findById(id).filter(s -> s.getStatus()==SubmissionStatus.APPROVED).orElseThrow(() -> new NoSuchElementException("Restaurant not found"));
        return photos.findBySubmission(submission).stream().map(p -> new PhotoView(p.getId(), p.getObjectKey(), p.getObjectKey(), p.getContentType(), p.getSizeBytes())).toList();
    }
    @GetMapping("/photos/{photoId}/content")
    ResponseEntity<byte[]> photoContent(@PathVariable("photoId") Long photoId) {
        SubmissionPhoto photo = photos.findById(photoId).orElseThrow(() -> new NoSuchElementException("Photo not found"));
        try (var content = minio.getObject(GetObjectArgs.builder().bucket(bucket).object(photo.getObjectKey()).build())) {
            return ResponseEntity.ok().header(HttpHeaders.CACHE_CONTROL, "public, max-age=86400").contentType(MediaType.parseMediaType(photo.getContentType())).body(content.readAllBytes());
        } catch (ErrorResponseException e) {
            if (NO_SUCH_KEY.equals(e.errorResponse().code())) throw new NoSuchElementException("Photo not found");
            throw new IllegalStateException("Cannot read photo from storage", e);
        } catch (Exception e) {
            throw new IllegalStateException("Cannot read photo from storage", e);
        }
    }
}
