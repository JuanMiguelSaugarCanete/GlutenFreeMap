package com.glutenfreemap.restaurant;
import io.minio.GetObjectArgs;
import io.minio.GetObjectResponse;
import io.minio.MinioClient;
import io.minio.errors.ErrorResponseException;
import io.minio.messages.ErrorResponse;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import java.io.ByteArrayInputStream;
import java.util.List;
import java.util.NoSuchElementException;
import java.util.Optional;
import java.util.UUID;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class PhotoViewControllerTest {
    private static final UUID RESTAURANT_ID = UUID.fromString("00000000-0000-0000-0000-000000000001");
    @Mock private SubmissionRepository repository;
    @Mock private SubmissionPhotoRepository photos;
    @Mock private MinioClient minio;
    private PhotoViewController controller;

    @BeforeEach
    void setUp() {
        controller = new PhotoViewController(repository, photos, minio, "test-bucket");
    }

    @Test
    @DisplayName("Escenario 2: restaurante aprobado sin fotos devuelve lista vacía")
    void approvedWithoutPhotosReturnsEmptyList() {
        RestaurantSubmission submission = submission(RESTAURANT_ID, SubmissionStatus.APPROVED);
        when(repository.findById(RESTAURANT_ID)).thenReturn(Optional.of(submission));
        when(photos.findBySubmission(submission)).thenReturn(List.of());
        assertThat(controller.restaurantPhotos(RESTAURANT_ID)).isEmpty();
        verify(photos).findBySubmission(submission);
    }

    @Test
    @DisplayName("Escenario 1: restaurante aprobado con 2 fotos devuelve 2 PhotoView con id, objectKey y contentType")
    void approvedWithPhotosReturnsViews() {
        RestaurantSubmission submission = submission(RESTAURANT_ID, SubmissionStatus.APPROVED);
        SubmissionPhoto p1 = photo(1L, "submissions/1/photos/1.jpg", "image/jpeg", 100);
        SubmissionPhoto p2 = photo(2L, "submissions/1/photos/2.png", "image/png", 200);
        when(repository.findById(RESTAURANT_ID)).thenReturn(Optional.of(submission));
        when(photos.findBySubmission(submission)).thenReturn(List.of(p1, p2));
        var views = controller.restaurantPhotos(RESTAURANT_ID);
        assertThat(views).hasSize(2);
        assertThat(views).extracting(PhotoView::id).containsExactly(1L, 2L);
        assertThat(views).extracting(PhotoView::objectKey).containsExactly("submissions/1/photos/1.jpg", "submissions/1/photos/2.png");
        assertThat(views).extracting(PhotoView::contentType).containsExactly("image/jpeg", "image/png");
        verify(photos).findBySubmission(submission);
    }

    @Test
    @DisplayName("Escenario 2 (error): restaurante inexistente lanza NoSuchElementException -> 404")
    void unknownRestaurantThrowsNotFound() {
        when(repository.findById(RESTAURANT_ID)).thenReturn(Optional.empty());
        assertThatThrownBy(() -> controller.restaurantPhotos(RESTAURANT_ID)).isInstanceOf(NoSuchElementException.class).hasMessageContaining("Restaurant");
        verifyNoInteractions(photos);
    }

    @Test
    @DisplayName("Escenario 2 (error): restaurante no aprobado lanza NoSuchElementException -> 404")
    void notApprovedRestaurantThrowsNotFound() {
        RestaurantSubmission submission = submission(RESTAURANT_ID, SubmissionStatus.PENDING);
        when(repository.findById(RESTAURANT_ID)).thenReturn(Optional.of(submission));
        assertThatThrownBy(() -> controller.restaurantPhotos(RESTAURANT_ID)).isInstanceOf(NoSuchElementException.class).hasMessageContaining("Restaurant");
        verifyNoInteractions(photos);
    }

    @Test
    @DisplayName("Escenario 1: sirve los bytes de la foto con Content-Type correcto y cache público de 1 día")
    void servesPhotoContentWithTypeAndCache() throws Exception {
        byte[] bytes = new byte[]{1, 2, 3, 4};
        SubmissionPhoto photo = photo(7L, "submissions/1/photos/7.jpg", "image/jpeg", bytes.length);
        GetObjectResponse storageResponse = new GetObjectResponse(null, "test-bucket", null, photo.getObjectKey(), new ByteArrayInputStream(bytes));
        when(photos.findById(7L)).thenReturn(Optional.of(photo));
        when(minio.getObject(any(GetObjectArgs.class))).thenReturn(storageResponse);
        var response = controller.photoContent(7L);
        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(response.getHeaders().getContentType()).isEqualTo(MediaType.IMAGE_JPEG);
        assertThat(response.getHeaders().getFirst("Cache-Control")).isEqualTo("public, max-age=86400");
        assertThat(response.getBody()).containsExactly(1, 2, 3, 4);
        verify(minio).getObject(any(GetObjectArgs.class));
    }

    @Test
    @DisplayName("Escenario 2 (error): foto inexistente lanza NoSuchElementException -> 404")
    void unknownPhotoThrowsNotFound() {
        when(photos.findById(99L)).thenReturn(Optional.empty());
        assertThatThrownBy(() -> controller.photoContent(99L)).isInstanceOf(NoSuchElementException.class).hasMessageContaining("Photo");
        verifyNoInteractions(minio);
    }

    @Test
    @DisplayName("Escenario 2 (error): objeto borrado en MinIO (NoSuchKey) se traduce a 404")
    void missingObjectInMinioThrowsNotFound() throws Exception {
        SubmissionPhoto photo = photo(7L, "submissions/1/photos/7.jpg", "image/jpeg", 4);
        ErrorResponseException missing = new ErrorResponseException(new ErrorResponse("NoSuchKey", "The specified key does not exist.", "test-bucket", photo.getObjectKey(), null, null, null), null, "GET");
        when(photos.findById(7L)).thenReturn(Optional.of(photo));
        when(minio.getObject(any(GetObjectArgs.class))).thenThrow(missing);
        assertThatThrownBy(() -> controller.photoContent(7L)).isInstanceOf(NoSuchElementException.class).hasMessageContaining("Photo");
        verify(minio).getObject(any(GetObjectArgs.class));
    }

    private RestaurantSubmission submission(UUID id, SubmissionStatus status) {
        RestaurantSubmission s = mock(RestaurantSubmission.class);
        when(s.getId()).thenReturn(id);
        when(s.getStatus()).thenReturn(status);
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
