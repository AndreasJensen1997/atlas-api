package app.endpoints;

import app.config.ApplicationConfig;
import app.config.HibernateTestConfig;
import app.dtos.journal.JournalEntryRequestDTO;
import app.dtos.journal.JournalRequestDTO;
import app.enums.JournalType;
import app.enums.Mood;
import app.enums.Visibility;
import app.testUtils.TestPopulator;
import app.utils.security.JWTToken;
import io.javalin.Javalin;
import io.restassured.RestAssured;
import io.restassured.http.ContentType;
import jakarta.persistence.EntityManagerFactory;
import org.junit.jupiter.api.*;

import java.time.LocalDate;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.*;

@TestInstance(TestInstance.Lifecycle.PER_CLASS)
public class JournalEndpointTest {

    private static Javalin app;
    private static EntityManagerFactory emf;
    private static ApplicationConfig applicationConfig;

    private TestPopulator.SeededData seeded;
    private String userToken;
    private String otherUserToken;

    @BeforeAll
    static void init() {
        emf = HibernateTestConfig.getEntityManagerFactory();
        applicationConfig = new ApplicationConfig(emf);
        app = applicationConfig.startServer(7777);

        RestAssured.baseURI = "http://localhost";
        RestAssured.port = 7777;
        RestAssured.basePath = "/api/v1";
    }

    @BeforeEach
    void setUp() {
        TestPopulator.cleanup(emf);
        seeded = TestPopulator.populate(emf);
        userToken = "Bearer " + JWTToken.generateToken(seeded.user1().getId());
        otherUserToken = "Bearer " + JWTToken.generateToken(seeded.user2().getId());
    }

    @AfterEach
    void tearDown() {
        TestPopulator.cleanup(emf);
    }

    @AfterAll
    static void shutDown() {
        if (app != null) {
            applicationConfig.stopServer(app);
        }
    }

    // ===== Helpers =====

    private int createJournal(String token, String title) {
        return given()
                .header("Authorization", token)
                .contentType(ContentType.JSON)
                .body(new JournalRequestDTO(title, "sub", JournalType.DREAM, Visibility.PRIVATE))
                .when().post("/journals")
                .then().statusCode(201)
                .extract().path("id");
    }

    private JournalEntryRequestDTO entry(String title) {
        return new JournalEntryRequestDTO(title, "Some text", LocalDate.of(2026, 5, 1), Mood.GOOD);
    }

    // ===== Journals =====

    @Test
    void createJournal_Success() {
        given()
                .header("Authorization", userToken)
                .contentType(ContentType.JSON)
                .body(new JournalRequestDTO("Dream journal", "What I dream about", JournalType.DREAM, Visibility.PUBLIC))
                .when().post("/journals")
                .then()
                .statusCode(201)
                .body("title", is("Dream journal"))
                .body("journalType", is("DREAM"))
                .body("visibility", is("PUBLIC"))
                .body("entryAmount", is(0))
                .body("entries", hasSize(0));
    }

    @Test
    void createJournal_BlankTitle_Returns400() {
        given()
                .header("Authorization", userToken)
                .contentType(ContentType.JSON)
                .body(new JournalRequestDTO(" ", "sub", JournalType.LIFE, Visibility.PRIVATE))
                .when().post("/journals")
                .then().statusCode(400);
    }

    @Test
    void createJournal_WithoutToken_Returns401() {
        given()
                .contentType(ContentType.JSON)
                .body(new JournalRequestDTO("x", "y", JournalType.LIFE, Visibility.PRIVATE))
                .when().post("/journals")
                .then().statusCode(401);
    }

    @Test
    void getAll_OnlyReturnsOwnJournals() {
        createJournal(userToken, "Mine");
        createJournal(otherUserToken, "Not mine");

        given().header("Authorization", userToken)
                .when().get("/journals")
                .then().statusCode(200)
                .body("$", hasSize(1))
                .body("[0].title", is("Mine"));
    }

    @Test
    void getAll_LeavesOutEntriesButKeepsTheCount() {
        int id = createJournal(userToken, "Life");
        given().header("Authorization", userToken).contentType(ContentType.JSON).body(entry("One"))
                .when().post("/journals/" + id + "/entries").then().statusCode(201);

        given().header("Authorization", userToken)
                .when().get("/journals")
                .then().statusCode(200)
                .body("[0].entryAmount", is(1))
                .body("[0].entries", hasSize(0));
    }

    @Test
    void getById_OtherUsersJournal_Returns404() {
        int id = createJournal(otherUserToken, "Secret");

        given().header("Authorization", userToken)
                .when().get("/journals/" + id)
                .then().statusCode(404);
    }

    @Test
    void updateJournal_Success() {
        int id = createJournal(userToken, "Old title");

        given()
                .header("Authorization", userToken)
                .contentType(ContentType.JSON)
                .body(new JournalRequestDTO("New title", "New sub", JournalType.TRAVEL, Visibility.PUBLIC))
                .when().put("/journals/" + id)
                .then().statusCode(200)
                .body("title", is("New title"))
                .body("journalType", is("TRAVEL"));
    }

    @Test
    void deleteJournal_Success() {
        int id = createJournal(userToken, "To delete");

        given().header("Authorization", userToken)
                .when().delete("/journals/" + id)
                .then().statusCode(200);

        given().header("Authorization", userToken)
                .when().get("/journals/" + id)
                .then().statusCode(404);
    }

    // ===== Entries =====

    @Test
    void addEntry_Success() {
        int id = createJournal(userToken, "Life");

        given()
                .header("Authorization", userToken)
                .contentType(ContentType.JSON)
                .body(entry("Day one"))
                .when().post("/journals/" + id + "/entries")
                .then().statusCode(201)
                .body("entryAmount", is(1))
                .body("entries[0].title", is("Day one"))
                .body("entries[0].mood", is("GOOD"))
                .body("entries[0].entryDate", contains(2026, 5, 1));
    }

    @Test
    void addEntry_BlankContent_Returns400() {
        int id = createJournal(userToken, "Life");

        given()
                .header("Authorization", userToken)
                .contentType(ContentType.JSON)
                .body(new JournalEntryRequestDTO("t", " ", null, null))
                .when().post("/journals/" + id + "/entries")
                .then().statusCode(400);
    }

    @Test
    void addEntry_ToOtherUsersJournal_Returns404() {
        int id = createJournal(otherUserToken, "Secret");

        given()
                .header("Authorization", userToken)
                .contentType(ContentType.JSON)
                .body(entry("Sneaky"))
                .when().post("/journals/" + id + "/entries")
                .then().statusCode(404);
    }

    @Test
    void updateEntry_Success() {
        int id = createJournal(userToken, "Life");
        int entryId = given()
                .header("Authorization", userToken).contentType(ContentType.JSON).body(entry("Before"))
                .when().post("/journals/" + id + "/entries")
                .then().statusCode(201).extract().path("entries[0].id");

        given()
                .header("Authorization", userToken)
                .contentType(ContentType.JSON)
                .body(new JournalEntryRequestDTO("After", "Changed", null, Mood.BAD))
                .when().put("/journals/" + id + "/entries/" + entryId)
                .then().statusCode(200)
                .body("entries[0].title", is("After"))
                .body("entries[0].mood", is("BAD"))
                // no date sent: the old one is kept (dates are sent as [year, month, day])
                .body("entries[0].entryDate", contains(2026, 5, 1));
    }

    @Test
    void removeEntry_Success() {
        int id = createJournal(userToken, "Life");
        int entryId = given()
                .header("Authorization", userToken).contentType(ContentType.JSON).body(entry("Bye"))
                .when().post("/journals/" + id + "/entries")
                .then().statusCode(201).extract().path("entries[0].id");

        given().header("Authorization", userToken)
                .when().delete("/journals/" + id + "/entries/" + entryId)
                .then().statusCode(200)
                .body("entryAmount", is(0))
                .body("entries", hasSize(0));
    }

    @Test
    void removeEntry_UnknownEntry_Returns404() {
        int id = createJournal(userToken, "Life");

        given().header("Authorization", userToken)
                .when().delete("/journals/" + id + "/entries/99999")
                .then().statusCode(404);
    }
}
