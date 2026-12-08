package app.controllers;

import app.exceptions.ApiException;
import app.services.ImageService;
import io.javalin.http.Context;
import io.javalin.http.HttpStatus;
import io.javalin.http.UploadedFile;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;

import static io.javalin.apibuilder.ApiBuilder.get;
import static io.javalin.apibuilder.ApiBuilder.post;

public class ImageController {

    // ===== Dependencies =====

    private final ImageService imageService;

    // ===== Constructor =====

    public ImageController(ImageService imageService) {
        this.imageService = imageService;
    }

    // ===== Request Handling =====

    // POST /api/v1/images   (multipart/form-data, field name "image")  ->  201 {"url": "/uploads/3/<uuid>.jpg"}
    public void upload(Context ctx) {
        Integer userId = ctx.attribute("userId");
        if (userId == null) {
            throw new ApiException(HttpStatus.UNAUTHORIZED, "User is not authenticated.");
        }

        UploadedFile file = ctx.uploadedFile("image");
        if (file == null) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "No file uploaded. Send it as multipart form field 'image'");
        }

        String url = imageService.save(file.content(), userId);
        ctx.status(HttpStatus.CREATED).json(Map.of("url", url));
    }

    // GET /uploads/{userId}/{filename}
    // Deliberately outside /api/*, so it needs no Authorization header. An <img src> tag cannot send one.
    // The file name is a random UUID, so the URL cannot be guessed.
    public void serve(Context ctx) throws IOException {
        Path path = imageService.resolve(ctx.pathParam("userId"), ctx.pathParam("filename"));

        ctx.header("Cache-Control", "public, max-age=31536000, immutable");
        ctx.header("X-Content-Type-Options", "nosniff");
        ctx.contentType(imageService.contentType(path));
        ctx.result(Files.newInputStream(path));
    }

    // ===== Endpoints =====

    /** Authenticated endpoints. Call inside path("api/v1", ...). */
    public void addEndpoints() {
        post("images", this::upload);
    }

    /** Public endpoints. Call outside the /api path. */
    public void addPublicEndpoints() {
        get("uploads/{userId}/{filename}", this::serve);
    }
}
