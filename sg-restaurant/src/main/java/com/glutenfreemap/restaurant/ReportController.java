package com.glutenfreemap.restaurant;

import jakarta.validation.Valid;
import org.springframework.http.*;
import org.springframework.web.bind.annotation.*;
import java.util.*;

@RestController
@RequestMapping("/api")
class ReportController {
    private final RestaurantReportRepository reports; private final SubmissionRepository submissions;
    ReportController(RestaurantReportRepository reports, SubmissionRepository submissions) { this.reports=reports; this.submissions=submissions; }
    @PostMapping("/public/restaurants/{id}/reports") @ResponseStatus(HttpStatus.CREATED)
    ReportView create(@PathVariable("id") UUID id, @Valid @RequestBody CreateReportRequest request, @RequestHeader(value = "X-Client-Id", defaultValue = "anonymous") String clientId) {
        RestaurantSubmission submission=submissions.findById(id).orElseThrow(() -> new NoSuchElementException("Submission not found"));
        if (reports.existsBySubmissionAndReporterIdentifier(submission, clientId)) throw new IllegalStateException("Ya has reportado este restaurante");
        RestaurantReport report=reports.save(new RestaurantReport(submission, clientId, request.reason(), request.comment()));
        return new ReportView(report.getId(), submission.getId(), submission.getName(), report.getReason(), report.getComment(), report.getStatus(), report.getCreatedAt());
    }
    @GetMapping("/review/reports")
    List<ReportView> list(@RequestParam(name="status", defaultValue="PENDING") ReportStatus status) {
        // SECURITY NOTE: sin autenticacion real aun — SecurityConfig permitAll (patron de /review/* existente)
        List<RestaurantReport> list=reports.findByStatus(status).stream().sorted(Comparator.comparing(RestaurantReport::getCreatedAt).reversed()).toList();
        if (list.isEmpty()) return List.of();
        Map<UUID, String> names=submissions.findAllById(list.stream().map(r -> r.getSubmission().getId()).toList()).stream().collect(java.util.stream.Collectors.toMap(RestaurantSubmission::getId, RestaurantSubmission::getName));
        return list.stream().map(r -> new ReportView(r.getId(), r.getSubmission().getId(), names.get(r.getSubmission().getId()), r.getReason(), r.getComment(), r.getStatus(), r.getCreatedAt())).toList();
    }
}
