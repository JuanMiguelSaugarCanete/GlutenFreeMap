package com.glutenfreemap.restaurant;
import io.minio.*;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;
import java.io.InputStream;
import java.util.*;
@Service
class PhotoService {
    static final long MAX_BYTES = 5L * 1024 * 1024;
    static final int MAX_PHOTOS = 5;
    private static final Set<String> ALLOWED = Set.of("image/jpeg", "image/jpg", "image/png", "image/webp");
    private final MinioClient minio;
    private final SubmissionPhotoRepository repository;
    private final String bucket;
    PhotoService(MinioClient minio, SubmissionPhotoRepository repository, @Value("${minio.bucket}") String bucket) { this.minio=minio; this.repository=repository; this.bucket=bucket; }
    @Transactional
    List<PhotoView> uploadPhotos(RestaurantSubmission submission, MultipartFile[] files) throws Exception {
        if (files == null || files.length == 0) return List.of();
        long existing = repository.countBySubmission(submission);
        if (existing + files.length > MAX_PHOTOS) throw new IllegalStateException("Maximum " + MAX_PHOTOS + " photos per submission allowed (already " + existing + ")");
        for (MultipartFile file : files) validate(file);
        ensureBucket();
        List<PhotoView> result = new ArrayList<>(files.length);
        for (MultipartFile file : files) {
            SubmissionPhoto photo = repository.save(new SubmissionPhoto(submission, file.getOriginalFilename(), file.getContentType(), file.getSize()));
            String ext = extension(file.getOriginalFilename(), file.getContentType());
            String key = "submissions/" + submission.getId() + "/photos/" + photo.getId() + "." + ext;
            try (InputStream content = file.getInputStream()) { minio.putObject(PutObjectArgs.builder().bucket(bucket).object(key).stream(content, file.getSize(), -1).contentType(file.getContentType()).build()); }
            photo.setObjectKey(key);
            result.add(new PhotoView(photo.getId(), key, key, photo.getContentType(), photo.getSizeBytes()));
        }
        return result;
    }
    private void validate(MultipartFile file) {
        if (file == null || file.isEmpty()) throw new IllegalArgumentException("File is empty");
        String type = file.getContentType();
        if (type == null || !ALLOWED.contains(type.toLowerCase(Locale.ROOT))) throw new IllegalArgumentException("Only JPEG, PNG, WebP images are allowed (got: " + type + ")");
        if (file.getSize() > MAX_BYTES) throw new IllegalArgumentException("Each photo must be at most 5MB (got: " + file.getSize() + " bytes)");
    }
    private void ensureBucket() throws Exception { if (!minio.bucketExists(BucketExistsArgs.builder().bucket(bucket).build())) minio.makeBucket(MakeBucketArgs.builder().bucket(bucket).build()); }
    private String extension(String filename, String contentType) {
        if (filename != null) { int dot = filename.lastIndexOf('.'); if (dot > 0 && dot < filename.length() - 1) return filename.substring(dot + 1).toLowerCase(Locale.ROOT); }
        return switch (contentType == null ? "" : contentType.toLowerCase(Locale.ROOT)) { case "image/png" -> "png"; case "image/webp" -> "webp"; default -> "jpg"; };
    }
}
