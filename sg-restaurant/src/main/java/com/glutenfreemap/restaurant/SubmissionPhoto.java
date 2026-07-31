package com.glutenfreemap.restaurant;
import jakarta.persistence.*;
import java.time.Instant;
@Entity @Table(name = "submission_photos")
class SubmissionPhoto {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY) private Long id;
    @ManyToOne(optional = false) @JoinColumn(name = "submission_id") private RestaurantSubmission submission;
    @Column(nullable = false) private String objectKey;
    @Column(nullable = false) private String contentType;
    @Column(nullable = false) private long sizeBytes;
    @Column(nullable = false) private String originalFilename;
    @Column(nullable = false) private Instant createdAt = Instant.now();
    protected SubmissionPhoto() {}
    SubmissionPhoto(RestaurantSubmission submission, String originalFilename, String contentType, long sizeBytes) { this.submission=submission; this.originalFilename=originalFilename; this.contentType=contentType; this.sizeBytes=sizeBytes; }
    public Long getId() { return id; }
    public String getObjectKey() { return objectKey; }
    public void setObjectKey(String objectKey) { this.objectKey=objectKey; }
    public String getContentType() { return contentType; }
    public long getSizeBytes() { return sizeBytes; }
    public String getOriginalFilename() { return originalFilename; }
    public RestaurantSubmission getSubmission() { return submission; }
}
