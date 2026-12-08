package app.services;

import app.exceptions.ApiException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.ByteArrayInputStream;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.hamcrest.MatcherAssert.assertThat;
import static org.hamcrest.Matchers.*;
import static org.junit.jupiter.api.Assertions.assertThrows;

/** Plain unit tests: no database and no server, only a temporary folder. */
class ImageServiceTest {

    // The first bytes of real files. The rest does not matter for the type check.
    private static final byte[] PNG = {(byte) 0x89, 'P', 'N', 'G', 0x0D, 0x0A, 0x1A, 0x0A, 0, 0, 0, 0};
    private static final byte[] JPG = {(byte) 0xFF, (byte) 0xD8, (byte) 0xFF, (byte) 0xE0, 0, 0};
    private static final byte[] WEBP = {'R', 'I', 'F', 'F', 0, 0, 0, 0, 'W', 'E', 'B', 'P'};

    @TempDir
    Path tempDir;

    private ImageService service;

    @BeforeEach
    void setUp() {
        service = new ImageService(tempDir);
    }

    private static InputStream upload(byte[] bytes) {
        return new ByteArrayInputStream(bytes);
    }

    // ===== Save =====

    @Test
    void save_Png_StoresFileUnderUserFolderAndReturnsUrl() {
        String url = service.save(upload(PNG), 7);

        assertThat(url, matchesPattern("^/uploads/7/[0-9a-f-]{36}\\.png$"));
        String fileName = url.substring(url.lastIndexOf('/') + 1);
        assertThat(Files.isRegularFile(tempDir.resolve("7").resolve(fileName)), is(true));
    }

    @Test
    void save_JpgAndWebp_GetCorrectExtension() {
        assertThat(service.save(upload(JPG), 1), endsWith(".jpg"));
        assertThat(service.save(upload(WEBP), 1), endsWith(".webp"));
    }

    @Test
    void save_NotAnImage_IsRejected() {
        byte[] text = "<script>alert(1)</script>".getBytes();

        ApiException e = assertThrows(ApiException.class, () -> service.save(upload(text), 1));

        assertThat(e.getStatusCode(), is(400));
    }

    @Test
    void save_EmptyFile_IsRejected() {
        ApiException e = assertThrows(ApiException.class, () -> service.save(upload(new byte[0]), 1));

        assertThat(e.getStatusCode(), is(400));
    }

    @Test
    void save_TooLarge_Gives413() {
        byte[] big = new byte[(int) ImageService.MAX_BYTES + 1];
        System.arraycopy(PNG, 0, big, 0, PNG.length);

        ApiException e = assertThrows(ApiException.class, () -> service.save(upload(big), 1));

        assertThat(e.getStatusCode(), is(413));
    }

    // ===== validateOwnedUrl =====

    @Test
    void validateOwnedUrl_NullOrBlank_ReturnsNull() {
        assertThat(service.validateOwnedUrl(null, 1), is(nullValue()));
        assertThat(service.validateOwnedUrl("  ", 1), is(nullValue()));
    }

    @Test
    void validateOwnedUrl_OwnExistingImage_ReturnsUrl() {
        String url = service.save(upload(PNG), 5);

        assertThat(service.validateOwnedUrl(url, 5), is(url));
    }

    @Test
    void validateOwnedUrl_SomeoneElsesImage_IsRejected() {
        String url = service.save(upload(PNG), 5);

        ApiException e = assertThrows(ApiException.class, () -> service.validateOwnedUrl(url, 6));

        assertThat(e.getStatusCode(), is(400));
    }

    @Test
    void validateOwnedUrl_FileDoesNotExist_IsRejected() {
        String url = "/uploads/5/3f2a9c1e-1111-2222-3333-444455556666.png";

        assertThrows(ApiException.class, () -> service.validateOwnedUrl(url, 5));
    }

    @Test
    void validateOwnedUrl_ArbitraryUrlOrPathTraversal_IsRejected() {
        assertThrows(ApiException.class, () -> service.validateOwnedUrl("https://evil.example/x.png", 1));
        assertThrows(ApiException.class, () -> service.validateOwnedUrl("/uploads/1/../2/secret.png", 1));
    }

    // ===== resolve =====

    @Test
    void resolve_ExistingImage_ReturnsPath() {
        String url = service.save(upload(PNG), 3);
        String[] parts = url.split("/");

        Path path = service.resolve(parts[2], parts[3]);

        assertThat(Files.isRegularFile(path), is(true));
        assertThat(service.contentType(path), is("image/png"));
    }

    @Test
    void resolve_PathTraversalOrUnknownName_Gives404() {
        ApiException traversal = assertThrows(ApiException.class, () -> service.resolve("1", "../../etc/passwd"));
        ApiException unknown = assertThrows(ApiException.class,
                () -> service.resolve("1", "3f2a9c1e-1111-2222-3333-444455556666.png"));

        assertThat(traversal.getStatusCode(), is(404));
        assertThat(unknown.getStatusCode(), is(404));
    }

    // ===== deleteQuietly =====

    @Test
    void deleteQuietly_RemovesFile_AndIgnoresMissingOrInvalid() {
        String url = service.save(upload(PNG), 2);
        String[] parts = url.split("/");

        service.deleteQuietly(url);
        assertThat(Files.exists(tempDir.resolve(parts[2]).resolve(parts[3])), is(false));

        // none of these may throw
        service.deleteQuietly(url);
        service.deleteQuietly(null);
        service.deleteQuietly("not-an-upload-url");
    }
}
