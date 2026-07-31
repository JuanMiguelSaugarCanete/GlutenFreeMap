package com.glutenfreemap.restaurant;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import java.util.NoSuchElementException;
import java.util.Optional;
import java.util.UUID;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class ReportControllerTest {
    private static final UUID SUBMISSION_ID = UUID.fromString("00000000-0000-0000-0000-000000000001");
    @Mock private RestaurantReportRepository reports;
    @Mock private SubmissionRepository submissions;
    private ReportController controller;

    @BeforeEach
    void setUp() {
        controller = new ReportController(reports, submissions);
    }

    @Test
    @DisplayName("Escenario 1: reporte exitoso crea un reporte PENDING y devuelve el view")
    void successfulReportCreatesPendingAndReturnsView() {
        RestaurantSubmission submission = submission(SUBMISSION_ID, "La Trastienda");
        when(submissions.findById(SUBMISSION_ID)).thenReturn(Optional.of(submission));
        when(reports.existsBySubmissionAndReporterIdentifier(submission, "client-1")).thenReturn(false);
        when(reports.save(any(RestaurantReport.class))).thenAnswer(invocation -> invocation.getArgument(0));
        ReportView view = controller.create(SUBMISSION_ID, new CreateReportRequest("closed", "Sigue anunciando gluten en el menú"), "client-1");
        assertThat(view).isNotNull();
        assertThat(view.submissionId()).isEqualTo(SUBMISSION_ID);
        assertThat(view.restaurantName()).isEqualTo("La Trastienda");
        assertThat(view.reason()).isEqualTo("closed");
        assertThat(view.comment()).isEqualTo("Sigue anunciando gluten en el menú");
        assertThat(view.status()).isEqualTo(ReportStatus.PENDING);
        assertThat(view.createdAt()).isNotNull();
        verify(reports).save(argThat(r -> r.getStatus() == ReportStatus.PENDING && "client-1".equals(r.getReporterIdentifier()) && "closed".equals(r.getReason())));
    }

    @Test
    @DisplayName("Escenario 2: segundo reporte del mismo clientId lanza IllegalStateException -> 409")
    void duplicateReportFromSameClientThrowsConflict() {
        RestaurantSubmission submission = submission(SUBMISSION_ID, "La Trastienda");
        when(submissions.findById(SUBMISSION_ID)).thenReturn(Optional.of(submission));
        when(reports.existsBySubmissionAndReporterIdentifier(submission, "client-1")).thenReturn(true);
        assertThatThrownBy(() -> controller.create(SUBMISSION_ID, new CreateReportRequest("closed", null), "client-1"))
            .isInstanceOf(IllegalStateException.class)
            .hasMessageContaining("reportado");
        verify(reports, never()).save(any(RestaurantReport.class));
    }

    @Test
    @DisplayName("Escenario 3: reporte sin comentario es válido")
    void reportWithoutCommentIsValid() {
        RestaurantSubmission submission = submission(SUBMISSION_ID, "La Trastienda");
        when(submissions.findById(SUBMISSION_ID)).thenReturn(Optional.of(submission));
        when(reports.existsBySubmissionAndReporterIdentifier(submission, "client-2")).thenReturn(false);
        when(reports.save(any(RestaurantReport.class))).thenAnswer(invocation -> invocation.getArgument(0));
        ReportView view = controller.create(SUBMISSION_ID, new CreateReportRequest("other", null), "client-2");
        assertThat(view.comment()).isNull();
        assertThat(view.reason()).isEqualTo("other");
        assertThat(view.status()).isEqualTo(ReportStatus.PENDING);
        verify(reports).save(argThat(r -> r.getComment() == null && "client-2".equals(r.getReporterIdentifier())));
    }

    @Test
    @DisplayName("Escenario 1 (error): restaurante inexistente lanza NoSuchElementException -> 404")
    void unknownSubmissionThrowsNotFound() {
        when(submissions.findById(SUBMISSION_ID)).thenReturn(Optional.empty());
        assertThatThrownBy(() -> controller.create(SUBMISSION_ID, new CreateReportRequest("closed", null), "client-1"))
            .isInstanceOf(NoSuchElementException.class)
            .hasMessageContaining("Submission");
        verifyNoInteractions(reports);
    }

    private RestaurantSubmission submission(UUID id, String name) {
        RestaurantSubmission s = mock(RestaurantSubmission.class);
        when(s.getId()).thenReturn(id);
        when(s.getName()).thenReturn(name);
        return s;
    }
}
