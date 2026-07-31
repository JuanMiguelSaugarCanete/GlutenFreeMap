package com.glutenfreemap.restaurant;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.*;

public interface RestaurantReportRepository extends JpaRepository<RestaurantReport, UUID> {
    List<RestaurantReport> findByStatus(ReportStatus status);
    boolean existsBySubmissionAndReporterIdentifier(RestaurantSubmission submission, String reporterIdentifier);
    List<RestaurantReport> findBySubmissionIdOrderByCreatedAtDesc(UUID submissionId);
    long countBySubmissionIdAndStatus(UUID submissionId, ReportStatus status);
}
