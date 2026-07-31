package com.glutenfreemap.restaurant;
import io.minio.MinioClient;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.springframework.kafka.core.KafkaTemplate;
import java.util.List;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class SubmissionPublicRestaurantsTest {
    @Mock private SubmissionRepository repository;
    @Mock private MenuDishRepository dishes;
    @Mock private KafkaTemplate<String, SubmissionCreatedEvent> kafka;
    @Mock private KafkaTemplate<String, SubmissionOcrEvent> kafkaOcr;
    @Mock private MinioClient minio;
    @Mock private GeocodingService geocoding;
    @Mock private PhotoService photos;
    private SubmissionController controller;

    @BeforeEach
    void setUp() {
        controller = new SubmissionController(repository, dishes, kafka, kafkaOcr, minio, "test-bucket", geocoding, photos);
    }

    @Test
    @DisplayName("HHUU-015: el endpoint público solo devuelve restaurantes no desactivados")
    void publicRestaurantsExcludeDeactivated() {
        RestaurantSubmission active = mock(RestaurantSubmission.class);
        when(active.isDeactivated()).thenReturn(false);
        RestaurantSubmission deactivated = mock(RestaurantSubmission.class);
        when(deactivated.isDeactivated()).thenReturn(true);
        when(repository.findByStatusAndDeactivatedFalse(SubmissionStatus.APPROVED)).thenReturn(List.of(active));
        var result = controller.approved();
        assertThat(result).containsExactly(active);
        assertThat(result).doesNotContain(deactivated);
        verify(repository).findByStatusAndDeactivatedFalse(SubmissionStatus.APPROVED);
        verify(repository, never()).findByStatus(SubmissionStatus.APPROVED);
    }
}
