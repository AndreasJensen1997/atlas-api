package app.controllers;

import app.exceptions.ApiException;
import app.services.ImageService;
import io.javalin.Javalin;
import io.javalin.http.HttpStatus;
import io.restassured.builder.RequestSpecBuilder;
import io.restassured.specification.RequestSpecification;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;
import java.util.Map;

import static io.javalin.apibuilder.ApiBuilder.path;
import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.*;
import static org.junit.jupiter.api.Assertions.assertArrayEquals;

/**
 * Tests the upload/serve endpoints over real HTTP, but without a database:
 * a tiny Javalin app with only the ImageController and a fake logged-in user (id 4).
 */
class ImageControllerTest {

    private static final byte[] PNG = {(byte) 0x89, 'P', 'N', 'G', 0x0D, 0x0A, 0x1A, 0x0A, 1, 2, 3, 4};

    @TempDir
    Path tempDir;

    private Javalin app;
    private RequestSpecification spec;

    @BeforeEach
    void setUp() {
        ImageController controller = new ImageController(new ImageService(tempDir));

        app = Javalin.create(config -> {
            config.http.maxRequestSize = ImageService.MAX_BYTES + 1_000_000L;
            config.router.apiBuilder(() -> {
                path("api/v1", controller::addEndpoints);
                controller.addPublicEndpoints();
            });
        });
        app.before("/api/*", ctx -> ctx.attribute("userId", 4)); // stands in for the real SecurityFilter
        app.exception(ApiException.class, (e, ctx) ->
                ctx.status(e.getStatusCode()).json(Map.of("status", e.getStatusCode(), "error", e.getMessage())));
        app.start(0);

        // Own request spec instead of the global RestAssured settings. Other test classes set
        // RestAssured.basePath = "/api/v1" globally and never reset it, which would break our URLs.
        spec = new RequestSpecBuilder()
                .setBaseUri("http://localhost")
                .setPort(app.port())
                .setBasePath("")
                .build();
    }

    @AfterEach
    void tearDown() {
        app.stop();
    }

    @Test
    void upload_Png_Gives201_AndFileCanBeFetchedWithoutToken() {
        String url = given(spec)
                .multiPart("image", "photo.png", PNG, "image/png")
                .when().post("/api/v1/images")
                .then().statusCode(201)
                .body("url", matchesPattern("^/uploads/4/[0-9a-f-]{36}\\.png$"))
                .extract().path("url");

        byte[] served = given(spec)
                .when().get(url)
                .then().statusCode(200)
                .contentType("image/png")
                .header("Cache-Control", containsString("immutable"))
                .header("X-Content-Type-Options", "nosniff")
                .extract().asByteArray();

        assertArrayEquals(PNG, served);
    }

    @Test
    void upload_NotAnImage_Gives400() {
        given(spec)
                .multiPart("image", "evil.png", "<html>hi</html>".getBytes(), "image/png")
                .when().post("/api/v1/images")
                .then().statusCode(400)
                .body("error", containsString("JPG, PNG and WebP"));
    }

    @Test
    void upload_WrongFieldName_Gives400() {
        given(spec)
                .multiPart("file", "photo.png", PNG, "image/png")
                .when().post("/api/v1/images")
                .then().statusCode(400)
                .body("error", containsString("'image'"));
    }

    @Test
    void upload_LargerThan1MB_StillWorks() {
        byte[] big = new byte[3 * 1024 * 1024];
        System.arraycopy(PNG, 0, big, 0, PNG.length);

        given(spec)
                .multiPart("image", "big.png", big, "image/png")
                .when().post("/api/v1/images")
                .then().statusCode(201);
    }

    @Test
    void serve_UnknownOrMaliciousPath_Gives404() {
        given(spec).when().get("/uploads/4/3f2a9c1e-1111-2222-3333-444455556666.png").then().statusCode(404);
        given(spec).when().get("/uploads/4/..%2F..%2Fetc%2Fpasswd").then().statusCode(404);
    }
}
