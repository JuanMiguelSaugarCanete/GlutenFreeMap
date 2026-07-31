package com.glutenfreemap.restaurant;
import jakarta.servlet.http.HttpServletRequest;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import java.time.Instant;
import java.util.NoSuchElementException;
import java.util.Optional;
import java.util.UUID;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class ReportResolveTest {
    private static final UUID REPORT_ID = UUID.fromString("00000000-0000-0000-0000-000000000001");
    private static final String TOKEN = "Bearer eyJhbGciOiJIUzI1NiJ9.eyJwcmVmZXJyZWRfdXNlcm5hbWUiOiJhZG1pbiJ9.sig";
    @Mock private RestaurantReportRepository reports;
    @Mock private SubmissionRepository submissions;
    @Mock private HttpServletRequest httpRequest;
    private ReportController controller;

    @BeforeEach
    void setUp() {
        controller = new ReportController(reports, submissions);
        when(httpRequest.getHeader("Authorization")).thenReturn(TOKEN);
    }

    @Test
    @DisplayName("Escenario 1: aprobar un reporte PENDING lo deja RESOLVED y desactiva el restaurante")
    void approveResolvesAndDeactivates() {
        RestaurantReport report = report(ReportStatus.PENDING, "Contiene gluten no declarado", "Lo vi en el menú");
        when(report.getStatus()).thenReturn(ReportStatus.PENDING, ReportStatus.RESOLVED);
        RestaurantSubmission submission = mock(RestaurantSubmission.class);
        when(report.getSubmission()).thenReturn(submission);
        when(reports.findById(REPORT_ID)).thenReturn(Optional.of(report));
        ReportView view = controller.resolve(REPORT_ID, new ResolveReportRequest(true, "Verificado con el local"), httpRequest);
        assertThat(view.status()).isEqualTo(ReportStatus.RESOLVED);
        verify(report).resolve(ReportStatus.RESOLVED, "admin", "Verificado con el local");
        verify(submission).deactivate();
        verify(submissions).save(submission);
        verify(reports).save(report);
    }

    @Test
    @DisplayName("Escenario 2: rechazar un reporte lo deja REJECTED y NO desactiva el restaurante")
    void rejectKeepsRestaurantActive() {
        RestaurantReport report = report(ReportStatus.PENDING, "Información incorrecta", "");
        when(report.getStatus()).thenReturn(ReportStatus.PENDING, ReportStatus.REJECTED);
        RestaurantSubmission submission = mock(RestaurantSubmission.class);
        when(report.getSubmission()).thenReturn(submission);
        when(reports.findById(REPORT_ID)).thenReturn(Optional.of(report));
        ReportView view = controller.resolve(REPORT_ID, new ResolveReportRequest(false, "No procede"), httpRequest);
        assertThat(view.status()).isEqualTo(ReportStatus.REJECTED);
        verify(report).resolve(ReportStatus.REJECTED, "admin", "No procede");
        verify(submission, never()).deactivate();
        verify(submissions, never()).save(any());
        verify(reports).save(report);
    }

    @Test
    @DisplayName("Escenario 3 (error): un reporte no PENDING lanza IllegalStateException")
    void nonPendingReportThrows() {
        RestaurantReport report = report(ReportStatus.RESOLVED, "Spam", "");
        when(reports.findById(REPORT_ID)).thenReturn(Optional.of(report));
        assertThatThrownBy(() -> controller.resolve(REPORT_ID, new ResolveReportRequest(true, ""), httpRequest))
            .isInstanceOf(IllegalStateException.class).hasMessageContaining("pending");
        verify(report, never()).resolve(any(), any(), any());
        verify(submissions, never()).save(any());
    }

    @Test
    @DisplayName("Escenario 3 (error): reporte inexistente lanza NoSuchElementException")
    void unknownReportThrows() {
        when(reports.findById(REPORT_ID)).thenReturn(Optional.empty());
        assertThatThrownBy(() -> controller.resolve(REPORT_ID, new ResolveReportRequest(true, ""), httpRequest))
            .isInstanceOf(NoSuchElementException.class).hasMessageContaining("Report");
    }

    @Test
    @DisplayName("Escenario 4: el comentario del admin es opcional (se guarda null si no se envía)")
    void optionalCommentIsSaved() {
        RestaurantReport report = report(ReportStatus.PENDING, "Queja", "");
        RestaurantSubmission submission = mock(RestaurantSubmission.class);
        when(report.getSubmission()).thenReturn(submission);
        when(reports.findById(REPORT_ID)).thenReturn(Optional.of(report));
        controller.resolve(REPORT_ID, new ResolveReportRequest(false, null), httpRequest);
        verify(report).resolve(ReportStatus.REJECTED, "admin", null);
        verify(reports).save(report);
    }

    private RestaurantReport report(ReportStatus status, String reason, String comment) {
        RestaurantReport r = mock(RestaurantReport.class);
        when(r.getId()).thenReturn(REPORT_ID);
        when(r.getStatus()).thenReturn(status);
        when(r.getReason()).thenReturn(reason);
        when(r.getComment()).thenReturn(comment);
        when(r.getCreatedAt()).thenReturn(Instant.parse("2026-07-31T10:00:00Z"));
        return r;
    }
}
