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
import java.util.NoSuchElementException;
import java.util.Optional;
import java.util.UUID;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class ReviewPhotoControllerTest {
    private static final UUID SUBMISSION_ID = UUID.fromString("00000000-0000-0000-0000-000000000001");
    @Mock private SubmissionRepository repository;
    @Mock private SubmissionPhotoRepository photos;
    private ReviewPhotoController controller;

    @BeforeEach
    void setUp() {
        controller = new ReviewPhotoController(repository, photos);
    }

    @Test
    @DisplayName("Escenario 1: propuesta con 2 fotos devuelve 2 PhotoView con id, objectKey y contentType")
    void submissionWithPhotosReturnsViews() {
        RestaurantSubmission submission = submission(SUBMISSION_ID);
        SubmissionPhoto p1 = photo(1L, "submissions/1/photos/1.jpg", "image/jpeg", 100);
        SubmissionPhoto p2 = photo(2L, "submissions/1/photos/2.png", "image/png", 200);
        when(repository.findById(SUBMISSION_ID)).thenReturn(Optional.of(submission));
        when(photos.findBySubmission(submission)).thenReturn(List.of(p1, p2));
        var views = controller.submissionPhotos(SUBMISSION_ID);
        assertThat(views).hasSize(2);
        assertThat(views).extracting(PhotoView::id).containsExactly(1L, 2L);
        assertThat(views).extracting(PhotoView::objectKey).containsExactly("submissions/1/photos/1.jpg", "submissions/1/photos/2.png");
        assertThat(views).extracting(PhotoView::contentType).containsExactly("image/jpeg", "image/png");
        verify(photos).findBySubmission(submission);
    }

    @Test
    @DisplayName("Escenario 2: propuesta sin fotos devuelve lista vacía (el panel muestra 'No hay fotos adjuntas')")
    void submissionWithoutPhotosReturnsEmptyList() {
        RestaurantSubmission submission = submission(SUBMISSION_ID);
        when(repository.findById(SUBMISSION_ID)).thenReturn(Optional.of(submission));
        when(photos.findBySubmission(submission)).thenReturn(List.of());
        assertThat(controller.submissionPhotos(SUBMISSION_ID)).isEmpty();
        verify(photos).findBySubmission(submission);
    }

    @Test
    @DisplayName("Escenario 2 (error): propuesta inexistente lanza NoSuchElementException -> 404")
    void unknownSubmissionThrowsNotFound() {
        when(repository.findById(SUBMISSION_ID)).thenReturn(Optional.empty());
        assertThatThrownBy(() -> controller.submissionPhotos(SUBMISSION_ID)).isInstanceOf(NoSuchElementException.class).hasMessageContaining("Submission");
        verifyNoInteractions(photos);
    }

    private RestaurantSubmission submission(UUID id) {
        RestaurantSubmission s = mock(RestaurantSubmission.class);
        when(s.getId()).thenReturn(id);
        return s;
    }

    private SubmissionPhoto photo(Long id, String objectKey, String contentType, long size) {
        SubmissionPhoto p = mock(SubmissionPhoto.class);
        when(p.getId()).thenReturn(id);
        when(p.getObjectKey()).thenReturn(objectKey);
        when(p.getContentType()).thenReturn(contentType);
        when(p.getSizeBytes()).thenReturn(size);
        return p;
    }
}
