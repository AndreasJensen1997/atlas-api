package app.services;

import app.exceptions.ApiException;
import io.javalin.http.HttpStatus;
import lombok.extern.slf4j.Slf4j;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.util.UUID;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Stores uploaded images on disk and keeps track of which user owns which file.
 *
 * Layout on disk:   {UPLOAD_DIR}/{userId}/{uuid}.{jpg|png|webp}
 * Public URL:       /uploads/{userId}/{uuid}.{jpg|png|webp}
 *
 * The database only stores the URL string. The file name is always generated here,
 * never taken from the client.
 */
@Slf4j
public class ImageService {

    public static final long MAX_BYTES = 10L * 1024 * 1024; // 10 MB

    private static final String UUID_REGEX = "[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}";
    private static final String EXT_REGEX = "(jpg|png|webp)";

    // "/uploads/3/3f2a....jpg"  ->  group 1 = user id, group 2 = file name
    private static final Pattern URL_PATTERN =
            Pattern.compile("^/uploads/(\\d+)/(" + UUID_REGEX + "\\." + EXT_REGEX + ")$");
    private static final Pattern FILE_NAME_PATTERN =
            Pattern.compile("^" + UUID_REGEX + "\\." + EXT_REGEX + "$");
    private static final Pattern USER_ID_PATTERN = Pattern.compile("^\\d+$");

    private final Path uploadDir;

    public ImageService() {
        this(Path.of(System.getenv().getOrDefault("UPLOAD_DIR", "uploads")));
    }

    public ImageService(Path uploadDir) {
        this.uploadDir = uploadDir.toAbsolutePath().normalize();
    }

    // ===== Save =====

    /** Validates the uploaded file content, stores it for the given user and returns its URL. */
    public String save(InputStream content, int userId) {
        byte[] bytes = readBytes(content);
        String extension = detectExtension(bytes);

        String fileName = UUID.randomUUID() + "." + extension;
        Path userDir = uploadDir.resolve(String.valueOf(userId));

        try {
            Files.createDirectories(userDir);
            Files.write(userDir.resolve(fileName), bytes, StandardOpenOption.CREATE_NEW);
        } catch (IOException e) {
            throw new ApiException(HttpStatus.INTERNAL_SERVER_ERROR, "Could not store the image", e);
        }

        return "/uploads/" + userId + "/" + fileName;
    }

    private byte[] readBytes(InputStream content) {
        try (InputStream in = content) {
            // Read one byte more than allowed, so we can tell "too large" without loading a huge file
            byte[] bytes = in.readNBytes((int) MAX_BYTES + 1);
            if (bytes.length > MAX_BYTES) {
                throw new ApiException(413, "Image is too large (max 10 MB)");
            }
            if (bytes.length == 0) {
                throw new ApiException(HttpStatus.BAD_REQUEST, "The uploaded file is empty");
            }
            return bytes;
        } catch (IOException e) {
            throw new ApiException(HttpStatus.INTERNAL_SERVER_ERROR, "Could not read the uploaded file", e);
        }
    }

    /**
     * Decides the file type from the first bytes of the file ("magic numbers"),
     * not from the file name or the Content-Type header, which the client can fake.
     */
    static String detectExtension(byte[] b) {
        if (b.length >= 3 && (b[0] & 0xFF) == 0xFF && (b[1] & 0xFF) == 0xD8 && (b[2] & 0xFF) == 0xFF) {
            return "jpg";
        }
        if (b.length >= 8
                && (b[0] & 0xFF) == 0x89 && b[1] == 'P' && b[2] == 'N' && b[3] == 'G'
                && b[4] == 0x0D && b[5] == 0x0A && b[6] == 0x1A && b[7] == 0x0A) {
            return "png";
        }
        if (b.length >= 12
                && b[0] == 'R' && b[1] == 'I' && b[2] == 'F' && b[3] == 'F'
                && b[8] == 'W' && b[9] == 'E' && b[10] == 'B' && b[11] == 'P') {
            return "webp";
        }
        throw new ApiException(HttpStatus.BAD_REQUEST, "Only JPG, PNG and WebP images are allowed");
    }

    // ===== Validate a URL that a client wants to attach to an entity =====

    /**
     * Returns the URL if it is empty (-> null) or points to an existing image owned by this user.
     * Otherwise it throws. This stops a user from attaching (or later deleting) someone else's image.
     */
    public String validateOwnedUrl(String url, int userId) {
        if (url == null || url.isBlank()) {
            return null;
        }

        Matcher m = URL_PATTERN.matcher(url);
        if (!m.matches() || Integer.parseInt(m.group(1)) != userId) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Invalid image URL");
        }
        if (!Files.isRegularFile(uploadDir.resolve(m.group(1)).resolve(m.group(2)))) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Image not found. Upload it first");
        }
        return url;
    }

    // ===== Serve =====

    /** Finds the file for /uploads/{userId}/{fileName}. Rejects anything that is not exactly our own naming. */
    public Path resolve(String userId, String fileName) {
        if (!USER_ID_PATTERN.matcher(userId).matches() || !FILE_NAME_PATTERN.matcher(fileName).matches()) {
            throw new ApiException(HttpStatus.NOT_FOUND, "Image not found");
        }
        Path path = uploadDir.resolve(userId).resolve(fileName).normalize();
        if (!path.startsWith(uploadDir) || !Files.isRegularFile(path)) {
            throw new ApiException(HttpStatus.NOT_FOUND, "Image not found");
        }
        return path;
    }

    public String contentType(Path path) {
        String name = path.getFileName().toString();
        if (name.endsWith(".png")) return "image/png";
        if (name.endsWith(".webp")) return "image/webp";
        return "image/jpeg";
    }

    // ===== Delete =====

    /** Deletes the file behind a stored URL. Never throws: a missing file must not break a delete/update. */
    public void deleteQuietly(String url) {
        if (url == null) return;

        Matcher m = URL_PATTERN.matcher(url);
        if (!m.matches()) return;

        try {
            Files.deleteIfExists(uploadDir.resolve(m.group(1)).resolve(m.group(2)));
        } catch (IOException e) {
            log.warn("Could not delete image {}: {}", url, e.getMessage());
        }
    }
}
