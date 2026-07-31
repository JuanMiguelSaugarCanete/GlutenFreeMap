package com.glutenfreemap.restaurant;

import jakarta.persistence.*;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "restaurant_reports")
public class RestaurantReport {
    @Id @GeneratedValue private UUID id;
    @ManyToOne(fetch = FetchType.LAZY) @JoinColumn(name = "submission_id", nullable = false) private RestaurantSubmission submission;
    @Column(nullable = false) private String reporterIdentifier;
    @Column(nullable = false) private String reason;
    @Column(columnDefinition = "TEXT") private String comment;
    @Enumerated(EnumType.STRING) @Column(nullable = false) private ReportStatus status = ReportStatus.PENDING;
    @Column(nullable = false) private Instant createdAt = Instant.now();
    private String resolvedBy;
    @Column(columnDefinition = "TEXT") private String resolutionComment;
    private Instant resolvedAt;
    protected RestaurantReport() {}
    public RestaurantReport(RestaurantSubmission submission, String reporterIdentifier, String reason, String comment) { this.submission=submission; this.reporterIdentifier=reporterIdentifier; this.reason=reason; this.comment=comment; }
    public UUID getId() { return id; }
    public RestaurantSubmission getSubmission() { return submission; }
    public String getReporterIdentifier() { return reporterIdentifier; }
    public String getReason() { return reason; }
    public String getComment() { return comment; }
    public ReportStatus getStatus() { return status; }
    public Instant getCreatedAt() { return createdAt; }
    public void resolve(ReportStatus status, String resolvedBy, String comment) { this.status=status; this.resolvedBy=resolvedBy; this.resolutionComment=comment; this.resolvedAt=Instant.now(); }
}
