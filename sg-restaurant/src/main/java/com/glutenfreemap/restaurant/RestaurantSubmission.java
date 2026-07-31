package com.glutenfreemap.restaurant;

import jakarta.persistence.*;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "restaurant_submissions")
public class RestaurantSubmission {
    @Id @GeneratedValue private UUID id;
    @Column(nullable = false) private String name;
    @Column(nullable = false) private String cuisineType;
    @Column(nullable = false) private String address;
    @Column(nullable = false) private String postalCode;
    @Column(nullable = false) private String locality;
    @Column(nullable = false) private boolean fullyGlutenFree;
    private String documentKey;
    @Enumerated(EnumType.STRING) @Column(nullable = false) private SubmissionStatus status = SubmissionStatus.PENDING;
    private String reviewComment;
    private String reviewedBy;
    @Column(nullable = false) private Instant createdAt = Instant.now();
    private Instant reviewedAt;
    private Double latitude;
    private Double longitude;
    private Double bboxSouth;
    private Double bboxNorth;
    private Double bboxWest;
    private Double bboxEast;
    private boolean deactivated;
    protected RestaurantSubmission() {}
    public RestaurantSubmission(CreateSubmissionRequest request) { name=request.name(); cuisineType=request.cuisineType(); address=request.address(); postalCode=request.postalCode(); locality=request.locality(); fullyGlutenFree=request.fullyGlutenFree(); documentKey=request.documentKey(); }
    public UUID getId() { return id; } public SubmissionStatus getStatus() { return status; }
    public String getDocumentKey() { return documentKey; }
    public String getName() { return name; }
    public String getCuisineType() { return cuisineType; }
    public String getAddress() { return address; }
    public String getPostalCode() { return postalCode; }
    public String getLocality() { return locality; }
    public boolean isFullyGlutenFree() { return fullyGlutenFree; }
    public Instant getCreatedAt() { return createdAt; }
    public Double getLatitude() { return latitude; }
    public Double getLongitude() { return longitude; }
    public Double getBboxSouth() { return bboxSouth; }
    public Double getBboxNorth() { return bboxNorth; }
    public Double getBboxWest() { return bboxWest; }
    public Double getBboxEast() { return bboxEast; }
    public boolean isDeactivated() { return deactivated; }
    public void setCoordinates(Double latitude, Double longitude) { this.latitude=latitude; this.longitude=longitude; }
    public void setBoundingBox(Double south, Double north, Double west, Double east) { this.bboxSouth=south; this.bboxNorth=north; this.bboxWest=west; this.bboxEast=east; }
    public void attachDocument(String documentKey) { this.documentKey=documentKey; this.status=SubmissionStatus.PROCESSING; }
    public void review(SubmissionStatus status, String reviewer, String comment) { this.status=status; reviewedBy=reviewer; reviewComment=comment; reviewedAt=Instant.now(); }
    public void setStatus(SubmissionStatus status) { this.status=status; }
    public void deactivate() { deactivated=true; }
}
