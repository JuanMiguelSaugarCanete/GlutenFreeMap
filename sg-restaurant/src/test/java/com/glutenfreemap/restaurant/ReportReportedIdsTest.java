package com.glutenfreemap.restaurant;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class ReportReportedIdsTest {
    private static final UUID REPORTED = UUID.fromString("00000000-0000-0000-0000-000000000101");
    private static final UUID CLEAN = UUID.fromString("00000000-0000-0000-0000-000000000102");
    @Mock private RestaurantReportRepository reports;
    @Mock private SubmissionRepository submissions;
    private ReportController controller;

    @BeforeEach
    void setUp() {
        controller = new ReportController(reports, submissions);
    }

    @Test
    @DisplayName("HHUU-016: devuelve los ids de restaurantes con reportes PENDING")
    void returnsPendingSubmissionIds() {
        RestaurantReport r1 = mock(RestaurantReport.class);
        RestaurantSubmission s1 = mock(RestaurantSubmission.class);
        when(s1.getId()).thenReturn(REPORTED);
        when(r1.getSubmission()).thenReturn(s1);
        when(r1.getStatus()).thenReturn(ReportStatus.PENDING);
        RestaurantReport r2 = mock(RestaurantReport.class);
        RestaurantSubmission s2 = mock(RestaurantSubmission.class);
        when(s2.getId()).thenReturn(CLEAN);
        when(r2.getSubmission()).thenReturn(s2);
        when(r2.getStatus()).thenReturn(ReportStatus.RESOLVED);
        when(reports.findByStatus(ReportStatus.PENDING)).thenReturn(List.of(r1));
        assertThat(controller.reportedIds()).isEqualTo(Set.of(REPORTED));
        assertThat(controller.reportedIds()).doesNotContain(CLEAN);
    }

    @Test
    @DisplayName("HHUU-016: sin reportes PENDING devuelve un conjunto vacio")
    void noPendingReportsReturnsEmptySet() {
        when(reports.findByStatus(ReportStatus.PENDING)).thenReturn(List.of());
        assertThat(controller.reportedIds()).isEmpty();
    }
}
