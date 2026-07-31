package com.glutenfreemap.restaurant;

import jakarta.validation.Valid;
import org.springframework.http.*;
import org.springframework.transaction.annotation.Transactional;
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
    @PostMapping("/review/reports/{id}") @Transactional
    ReportView resolve(@PathVariable("id") UUID id, @Valid @RequestBody ResolveReportRequest request, jakarta.servlet.http.HttpServletRequest httpRequest) {
        RestaurantReport report=reports.findById(id).orElseThrow(() -> new NoSuchElementException("Report not found"));
        if (report.getStatus()!=ReportStatus.PENDING) throw new IllegalStateException("Only pending reports can be resolved");
        report.resolve(request.approved()?ReportStatus.RESOLVED:ReportStatus.REJECTED, reviewerFrom(httpRequest), request.comment());
        if (request.approved()) { RestaurantSubmission submission=report.getSubmission(); submission.deactivate(); submissions.save(submission); }
        reports.save(report);
        return new ReportView(report.getId(), report.getSubmission().getId(), report.getSubmission().getName(), report.getReason(), report.getComment(), report.getStatus(), report.getCreatedAt());
    }
    @GetMapping("/public/restaurants/reported-ids")
    Set<UUID> reportedIds() {
        Set<UUID> ids=new HashSet<>();
        for (RestaurantReport r: reports.findByStatus(ReportStatus.PENDING)) ids.add(r.getSubmission().getId());
        return ids;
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
}
