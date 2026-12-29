package app.config;

import app.controllers.*;
import app.daos.generics.UserOwnedDAO;
import app.daos.user.UserDAO;
import app.daos.userOwned.*;
import app.enums.Role;
import app.enums.TargetType;
import app.exceptions.ApiException;
import app.mappers.*;
import app.services.*;
import app.utils.security.SecurityFilter;
import app.utils.websocket.ConnectionRegistry;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import io.javalin.Javalin;
import io.javalin.apibuilder.EndpointGroup;
import io.javalin.config.JavalinConfig;
import io.javalin.json.JavalinJackson;
import io.javalin.security.RouteRole;
import jakarta.persistence.EntityManagerFactory;
import lombok.Getter;
import lombok.extern.slf4j.Slf4j;
import io.javalin.validation.ValidationException;
import io.javalin.http.HttpStatus;


import java.util.Map;
import java.util.Set;
import java.util.concurrent.Executor;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

import static io.javalin.apibuilder.ApiBuilder.path;

@Slf4j
public class ApplicationConfig implements EndpointGroup {

    AuthController authController;
    GeminiPromptController geminiPromptController;
    ChapterController chapterController;
    ImageController imageController;
    MemoryController memoryController;
    StoryController storyController;
    ArtifactController artifactController;
    PersonController personController;
    PlaceController placeController;
    TimeCapsuleController timeCapsuleController;
    FragmentController fragmentController;
    MentionController mentionController;
    EntityListController entityListController;
    JournalController journalController;
    UserController userController;
    DevlogController devlogController;
    NotificationController notificationController;
    ArtifactTypeController artifactTypeController;

    UserService userService;

    @Getter
    TimeCapsuleService timeCapsuleService;

    ExecutorService executor;

    @Getter
    ConnectionRegistry connectionRegistry;
    NotificationSocketController notificationSocketController;

    public ApplicationConfig(EntityManagerFactory emf) {

        // ===== Executor (background work) =====
        executor = Executors.newFixedThreadPool(2);

        // ===== User =====

        UserDAO userDAO = new UserDAO(emf);
        userService = new UserService(userDAO);
        authController = new AuthController(userService);
        userController = new UserController(userService);

        // ===== Websocket =====

        connectionRegistry = new ConnectionRegistry();
        notificationSocketController = new NotificationSocketController(connectionRegistry, userService);

        // ===== Gemini prompt =====

        GeminiPromptDAO geminiPromptDAO = new GeminiPromptDAO(emf);
        GeminiPromptService geminiPromptService = new GeminiPromptService(geminiPromptDAO, userService);
        geminiPromptController = new GeminiPromptController(geminiPromptService);

        // ===== Image =====

        ImageService imageService = new ImageService();
        imageController = new ImageController(imageService);

        // ===== Chapter =====

        ChapterDAO chapterDAO = new ChapterDAO(emf);
        ChapterMapper chapterMapper = new ChapterMapper();
        ChapterService chapterService = new ChapterService(chapterDAO, userService, chapterMapper, imageService);
        chapterController = new ChapterController(chapterService, chapterMapper);

        // ===== Story =====

        StoryDAO storyDAO = new StoryDAO(emf);
        StoryMapper storyMapper = new StoryMapper();
        StoryService storyService = new StoryService(storyDAO, userService, storyMapper, imageService);
        storyController = new StoryController(storyService, storyMapper);

        // ===== Memory =====

        MemoryDAO memoryDAO = new MemoryDAO(emf);
        MemoryMapper memoryMapper = new MemoryMapper();
        MemoryService memoryService = new MemoryService(memoryDAO, userService, memoryMapper, imageService);
        memoryController = new MemoryController(memoryService, memoryMapper);

        // ===== Artifact type =====

        ArtifactTypeDAO artifactTypeDAO = new ArtifactTypeDAO(emf);
        ArtifactTypeService artifactTypeService = new ArtifactTypeService(artifactTypeDAO);
        artifactTypeController = new ArtifactTypeController(artifactTypeService);

        // ===== Artifact =====

        ArtifactDAO artifactDAO = new ArtifactDAO(emf);
        ArtifactMapper artifactMapper = new ArtifactMapper();
        ArtifactService artifactService = new ArtifactService(artifactDAO, userService, artifactTypeService, artifactMapper, imageService);
        artifactController = new ArtifactController(artifactService, artifactMapper);

        // ===== Person =====

        PersonDAO personDAO = new PersonDAO(emf);
        PersonMapper personMapper = new PersonMapper();
        PersonService personService = new PersonService(personDAO, userService, personMapper, imageService);
        personController = new PersonController(personService, personMapper);

        // ===== Place =====

        PlaceDAO placeDAO = new PlaceDAO(emf);
        PlaceMapper placeMapper = new PlaceMapper();
        PlaceService placeService = new PlaceService(placeDAO, userService, placeMapper, imageService);
        placeController = new PlaceController(placeService, placeMapper);


        // ===== Fragment =====

        FragmentDAO fragmentDAO = new FragmentDAO(emf);
        FragmentMapper fragmentMapper = new FragmentMapper();
        FragmentService fragmentService = new FragmentService(fragmentDAO, userService, fragmentMapper);
        fragmentController = new FragmentController(fragmentService, fragmentMapper);

        // ===== Mention =====

        Map<TargetType, UserOwnedDAO<?, Integer>> pageDaos = Map.of(
                TargetType.CHAPTER, chapterDAO,
                TargetType.STORY, storyDAO,
                TargetType.MEMORY, memoryDAO,
                TargetType.ARTIFACT, artifactDAO,
                TargetType.PERSON, personDAO,
                TargetType.PLACE, placeDAO
        );

        MentionDAO mentionDAO = new MentionDAO(emf);
        MentionMapper mentionMapper = new MentionMapper();
        MentionService mentionService = new MentionService(mentionDAO, userService, mentionMapper, pageDaos);
        mentionController = new MentionController(mentionService);


        // ===== EntityList =====
        EntityListDAO entityListDAO = new EntityListDAO(emf);
        EntityListMapper entityListMapper = new EntityListMapper();
        EntityListService entityListService = new EntityListService(entityListDAO, userService, entityListMapper, imageService);
        entityListController = new EntityListController(entityListService, entityListMapper);

        // ===== Journal =====
        JournalDAO journalDAO = new JournalDAO(emf);
        JournalMapper journalMapper = new JournalMapper();
        JournalService journalService = new JournalService(journalDAO, userService, journalMapper, imageService);
        journalController = new JournalController(journalService, journalMapper);

        // ===== Notification =====
        NotificationDAO notificationDAO = new NotificationDAO(emf);
        NotificationMapper notificationMapper = new NotificationMapper();
        NotificationService notificationService = new NotificationService(notificationDAO, userService, notificationMapper, connectionRegistry);
        notificationController = new NotificationController(notificationService, notificationMapper);

        // ===== Devlog =====
        DevlogDAO devlogDAO = new DevlogDAO(emf);
        DevlogMapper devlogMapper = new DevlogMapper();
        DevlogService devlogService = new DevlogService(devlogDAO, userService, devlogMapper, notificationService, executor);
        devlogController = new DevlogController(devlogService, devlogMapper);


        // ===== Time capsule =====
        TimeCapsuleDAO timeCapsuleDAO = new TimeCapsuleDAO(emf);
        TimeCapsuleMapper timeCapsuleMapper = new TimeCapsuleMapper();
        timeCapsuleService = new TimeCapsuleService(timeCapsuleDAO, notificationService, userService, timeCapsuleMapper);
        timeCapsuleController = new TimeCapsuleController(timeCapsuleService, timeCapsuleMapper);

    }


    @Override
    public void addEndpoints() {
        path("api/v1", () -> {
            authController.addEndpoints();
            geminiPromptController.addEndpoints();
            imageController.addEndpoints();
            chapterController.addEndpoints();
            memoryController.addEndpoints();
            storyController.addEndpoints();
            artifactController.addEndpoints();
            artifactTypeController.addEndpoints();
            personController.addEndpoints();
            placeController.addEndpoints();
            timeCapsuleController.addEndpoints();
            fragmentController.addEndpoints();
            mentionController.addEndpoints();
            entityListController.addEndpoints();
            journalController.addEndpoints();
            userController.addEndpoints();
            devlogController.addEndpoints();
            notificationController.addEndpoints();
        });

        // Images are served outside /api, so <img src> works without an Authorization header
        imageController.addPublicEndpoints();

        notificationSocketController.addEndpoints(); 
    }


    public void configuration(JavalinConfig javalinConfig) {
        javalinConfig.jsonMapper(new JavalinJackson().updateMapper(mapper -> {
            mapper.registerModule(new JavaTimeModule());

        }));

        // ===== Uploads =====
        // Default max request size is 1 MB. Images can be up to ImageService.MAX_BYTES (10 MB).
        javalinConfig.http.maxRequestSize = ImageService.MAX_BYTES + 1_000_000L;

        // ===== CORS =====
        javalinConfig.bundledPlugins.enableCors(cors -> cors.addRule(rule -> {
            rule.allowHost("http://localhost:5173");
            rule.allowHost("https://atlas.app.andreasjensen.dk");
        }));


        // ===== Define API Routes =====
        javalinConfig.router.apiBuilder(this);

    }


    public Javalin startServer(int port) {
        var app = Javalin.create(this::configuration);

        // ===== Security Filter =====
        app.before("/api/*", ctx -> SecurityFilter.verifyToken(ctx, userService));

        // ===== Role validation =====
        app.beforeMatched(ctx -> {
            Set<RouteRole> required = ctx.routeRoles();

            if (required.isEmpty()) {
                return;
            }

            Role role = ctx.attribute("role");
            if (role == null || !required.contains(role)) {
                throw new ApiException(HttpStatus.FORBIDDEN, "You do not have access to this resource");
            }
        });

        // ===== Global Exception Handling =====

        // 1. Javalin Validation Exception (400 Bad Request)
        // Triggered by ctx.bodyValidator(...) when validation rules fail
        app.exception(ValidationException.class, (e, ctx) -> {
            log.warn("Validation Error: {}", e.getErrors());
            ctx.status(HttpStatus.BAD_REQUEST).json(Map.of(
                    "status", 400,
                    "error", e.getErrors()
            ));
        });

        // 2. Custom Business/API Exceptions (400, 401, 403, 404, etc.)
        // Thrown intentionally from services (e.g., throw new ApiException(HttpStatus.NOT_FOUND, "Chapter not found"))
        app.exception(ApiException.class, (e, ctx) -> {
            if (e.getStatusCode() >= 500) {
                log.error("API Exception ({}): {}", e.getStatusCode(), e.getMessage(), e); // with stack trace + cause
            } else {
                log.warn("API Exception ({}): {}", e.getStatusCode(), e.getMessage());
            }
            ctx.status(e.getStatusCode()).json(Map.of(
                    "status", e.getStatusCode(),
                    "error", e.getMessage()
            ));
        });

        // 3. Bad Input / Argument Exception (400 Bad Request)
        // Thrown when invalid parameters or primitive conversions fail (e.g., Integer.parseInt)
        app.exception(IllegalArgumentException.class, (e, ctx) -> {
            log.warn("Illegal Argument: {}", e.getMessage());
            ctx.status(HttpStatus.BAD_REQUEST).json(Map.of(
                    "status", 400,
                    "error", e.getMessage()
            ));
        });

        // 4. JPA Entity Not Found (404 Not Found)
        // Thrown by Hibernate/JPA if an entity is missing during lookup
        app.exception(jakarta.persistence.EntityNotFoundException.class, (e, ctx) -> {
            log.warn("Entity Not Found: {}", e.getMessage());
            ctx.status(HttpStatus.NOT_FOUND).json(Map.of(
                    "status", 404,
                    "error", e.getMessage()
            ));
        });

        // 5. Fallback Catch-All (500 Internal Server Error) - MUST BE LAST!
        // Catches unexpected crashes or database failure bugs
        app.exception(Exception.class, (e, ctx) -> {
            log.error("Unhandled Internal Server Error", e);
            ctx.status(HttpStatus.INTERNAL_SERVER_ERROR).json(Map.of(
                    "status", 500,
                    "error", "An unexpected internal server error occurred."
            ));
        });

        app.start(port);
        return app;
    }


    public void shutdown() {
        executor.shutdown();
    }

    public void stopServer(Javalin app) {
        app.stop();
        shutdown();
    }


}
