package com.glutenfreemap.restaurant;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class ReportListTest {
    @Mock private RestaurantReportRepository reports;
    @Mock private SubmissionRepository submissions;
    private ReportController controller;

    @BeforeEach
    void setUp() {
        controller = new ReportController(reports, submissions);
    }

    @Test
    @DisplayName("Escenario 1: devuelve los reportes ordenados por fecha descendente (más recientes primero)")
    void reportsAreSortedByDateDescending() {
        RestaurantReport older = report(UUID.randomUUID(), UUID.randomUUID(), "motivo", "comentario", ReportStatus.PENDING, Instant.parse("2026-07-28T10:00:00Z"));
        RestaurantReport newer = report(UUID.randomUUID(), UUID.randomUUID(), "motivo", "comentario", ReportStatus.PENDING, Instant.parse("2026-07-30T10:00:00Z"));
        when(reports.findByStatus(ReportStatus.PENDING)).thenReturn(List.of(older, newer));
        when(submissions.findAllById(any())).thenReturn(List.of());
        var views = controller.list(ReportStatus.PENDING);
        assertThat(views).extracting(ReportView::createdAt).containsExactly(newer.getCreatedAt(), older.getCreatedAt());
        verify(reports).findByStatus(ReportStatus.PENDING);
    }

    @Test
    @DisplayName("Escenario 2: mapea el nombre del restaurante desde SubmissionRepository")
    void mapsRestaurantNameFromSubmission() {
        UUID submissionId = UUID.fromString("00000000-0000-0000-0000-000000000101");
        RestaurantReport r = report(UUID.fromString("00000000-0000-0000-0000-000000000001"), submissionId, "Motivo", "Comentario", ReportStatus.PENDING, Instant.parse("2026-07-30T10:00:00Z"));
        RestaurantSubmission s = mock(RestaurantSubmission.class);
        when(s.getId()).thenReturn(submissionId);
        when(s.getName()).thenReturn("La Trastienda");
        when(reports.findByStatus(ReportStatus.PENDING)).thenReturn(List.of(r));
        when(submissions.findAllById(List.of(submissionId))).thenReturn(List.of(s));
        var views = controller.list(ReportStatus.PENDING);
        assertThat(views).hasSize(1);
        assertThat(views.get(0).restaurantName()).isEqualTo("La Trastienda");
        assertThat(views.get(0).reason()).isEqualTo("Motivo");
        assertThat(views.get(0).comment()).isEqualTo("Comentario");
        assertThat(views.get(0).status()).isEqualTo(ReportStatus.PENDING);
        verify(submissions).findAllById(List.of(submissionId));
    }

    @Test
    @DisplayName("Escenario 3: sin reportes para el estado devuelve una lista vacía")
    void emptyReportsReturnEmptyList() {
        when(reports.findByStatus(ReportStatus.REJECTED)).thenReturn(List.of());
        assertThat(controller.list(ReportStatus.REJECTED)).isEmpty();
        verify(reports).findByStatus(ReportStatus.REJECTED);
        verifyNoInteractions(submissions);
    }

    private RestaurantReport report(UUID id, UUID submissionId, String reason, String comment, ReportStatus status, Instant createdAt) {
        RestaurantReport r = mock(RestaurantReport.class);
        RestaurantSubmission s = mock(RestaurantSubmission.class);
        when(r.getId()).thenReturn(id);
        when(s.getId()).thenReturn(submissionId);
        when(r.getSubmission()).thenReturn(s);
        when(r.getReason()).thenReturn(reason);
        when(r.getComment()).thenReturn(comment);
        when(r.getStatus()).thenReturn(status);
        when(r.getCreatedAt()).thenReturn(createdAt);
        return r;
    }
}
