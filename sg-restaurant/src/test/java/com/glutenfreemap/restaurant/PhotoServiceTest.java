package com.glutenfreemap.restaurant;
import io.minio.BucketExistsArgs;
import io.minio.MinioClient;
import io.minio.PutObjectArgs;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.web.multipart.MultipartFile;
import java.lang.reflect.Field;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicLong;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class PhotoServiceTest {
    private static final UUID SUBMISSION_ID = UUID.fromString("00000000-0000-0000-0000-000000000001");
    @Mock private MinioClient minio;
    @Mock private SubmissionPhotoRepository repository;
    private PhotoService service;
    private final AtomicLong idSeq = new AtomicLong(1);

    @BeforeEach
    void setUp() throws Exception {
        service = new PhotoService(minio, repository, "test-bucket");
        lenient().when(minio.bucketExists(any(BucketExistsArgs.class))).thenReturn(true);
        when(repository.save(any(SubmissionPhoto.class))).thenAnswer(inv -> { SubmissionPhoto p = inv.getArgument(0); assignId(p); return p; });
    }

    @Test
    @DisplayName("Escenario 1: 3 jpegs de 2MB se suben a MinIO, se persisten y devuelven 3 PhotoView")
    void uploadsValidJpegs() throws Exception {
        when(repository.countBySubmission(any())).thenReturn(0L);
        MultipartFile f1 = new MockMultipartFile("files", "a.jpg", "image/jpeg", new byte[2 * 1024 * 1024]);
        MultipartFile f2 = new MockMultipartFile("files", "b.jpg", "image/jpeg", new byte[2 * 1024 * 1024]);
        MultipartFile f3 = new MockMultipartFile("files", "c.jpg", "image/jpeg", new byte[2 * 1024 * 1024]);
        var views = service.uploadPhotos(submission(), new MultipartFile[]{f1, f2, f3});
        assertThat(views).hasSize(3);
        assertThat(views).extracting(PhotoView::contentType).containsOnly("image/jpeg");
        assertThat(views).extracting(PhotoView::objectKey).allSatisfy(k -> { assertThat((String) k).startsWith("submissions/" + SUBMISSION_ID + "/photos/"); assertThat((String) k).endsWith(".jpg"); });
        verify(minio, times(3)).putObject(any(PutObjectArgs.class));
        verify(repository, times(3)).save(any(SubmissionPhoto.class));
    }

    @Test
    @DisplayName("Escenario 1 (variante): acepta imágenes PNG y WebP además de JPEG")
    void acceptsPngAndWebp() throws Exception {
        when(repository.countBySubmission(any())).thenReturn(0L);
        MultipartFile png = new MockMultipartFile("files", "a.png", "image/png", new byte[1024]);
        MultipartFile webp = new MockMultipartFile("files", "b.webp", "image/webp", new byte[1024]);
        var views = service.uploadPhotos(submission(), new MultipartFile[]{png, webp});
        assertThat(views).hasSize(2);
        assertThat(views).extracting(PhotoView::contentType).containsExactlyInAnyOrder("image/png", "image/webp");
        assertThat(views).extracting(PhotoView::objectKey).anySatisfy(k -> assertThat((String) k).endsWith(".png")).anySatisfy(k -> assertThat((String) k).endsWith(".webp"));
    }

    @Test
    @DisplayName("Escenario 2: un PDF se rechaza con IllegalArgumentException indicando tipos admitidos")
    void rejectsPdfByType() {
        MultipartFile pdf = new MockMultipartFile("files", "menu.pdf", "application/pdf", new byte[10 * 1024 * 1024]);
        assertThatThrownBy(() -> service.uploadPhotos(submission(), new MultipartFile[]{pdf})).isInstanceOf(IllegalArgumentException.class).hasMessageContaining("JPEG, PNG, WebP");
        verifyNoInteractions(minio);
        verify(repository, never()).save(any());
    }

    @Test
    @DisplayName("Escenario 2: una imagen de 6MB se rechaza con IllegalArgumentException indicando 5MB")
    void rejectsOversized() {
        MultipartFile big = new MockMultipartFile("files", "huge.jpg", "image/jpeg", new byte[6 * 1024 * 1024]);
        assertThatThrownBy(() -> service.uploadPhotos(submission(), new MultipartFile[]{big})).isInstanceOf(IllegalArgumentException.class).hasMessageContaining("5MB");
        verifyNoInteractions(minio);
        verify(repository, never()).save(any());
    }

    @Test
    @DisplayName("Escenario 3: 5 fotos existentes + 1 nueva = IllegalStateException (máximo 5)")
    void rejectsExceedingLimit() {
        when(repository.countBySubmission(any())).thenReturn(5L);
        MultipartFile extra = new MockMultipartFile("files", "extra.jpg", "image/jpeg", new byte[1024]);
        assertThatThrownBy(() -> service.uploadPhotos(submission(), new MultipartFile[]{extra})).isInstanceOf(IllegalStateException.class).hasMessageContaining("5");
        verifyNoInteractions(minio);
        verify(repository, never()).save(any());
    }

    @Test
    @DisplayName("Escenario 3 (variante): 4 existentes + 2 nuevas = solo se sube 1; el segundo se rechaza")
    void rejectsPartialBatchWhenLimitReached() {
        when(repository.countBySubmission(any())).thenReturn(4L);
        MultipartFile a = new MockMultipartFile("files", "a.jpg", "image/jpeg", new byte[100]);
        MultipartFile b = new MockMultipartFile("files", "b.jpg", "image/jpeg", new byte[100]);
        assertThatThrownBy(() -> service.uploadPhotos(submission(), new MultipartFile[]{a, b})).isInstanceOf(IllegalStateException.class).hasMessageContaining("5");
        verifyNoInteractions(minio);
        verify(repository, never()).save(any());
    }

    @Test
    @DisplayName("Escenario 4: lista vacía no sube nada, no persiste y devuelve lista vacía")
    void emptyListIsNoOp() throws Exception {
        var views = service.uploadPhotos(submission(), new MultipartFile[]{});
        assertThat(views).isEmpty();
        verifyNoInteractions(minio);
        verify(repository, never()).save(any());
        verify(repository, never()).countBySubmission(any());
    }

    @Test
    @DisplayName("Escenario 4 (variante): array null se trata como lista vacía y no lanza NPE")
    void nullArrayIsNoOp() throws Exception {
        var views = service.uploadPhotos(submission(), null);
        assertThat(views).isEmpty();
        verifyNoInteractions(minio);
    }

    private RestaurantSubmission submission() {
        RestaurantSubmission s = mock(RestaurantSubmission.class);
        when(s.getId()).thenReturn(SUBMISSION_ID);
        return s;
    }

    private void assignId(SubmissionPhoto p) throws Exception {
        Field f = SubmissionPhoto.class.getDeclaredField("id");
        f.setAccessible(true);
        f.set(p, idSeq.getAndIncrement());
    }
}
