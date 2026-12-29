package app.daos;

import app.config.HibernateTestConfig;
import app.daos.userOwned.JournalDAO;
import app.entities.Journal;
import app.entities.JournalEntry;
import app.entities.User;
import app.enums.JournalType;
import app.enums.Mood;
import app.enums.Visibility;
import app.testUtils.TestPopulator;
import jakarta.persistence.EntityManagerFactory;
import org.junit.jupiter.api.*;

import java.time.LocalDate;
import java.util.List;

import static org.hamcrest.MatcherAssert.assertThat;
import static org.hamcrest.Matchers.*;

@TestInstance(TestInstance.Lifecycle.PER_CLASS)
class JournalDAOTest {

    private final EntityManagerFactory emf = HibernateTestConfig.getEntityManagerFactory();
    private JournalDAO journalDAO;
    private TestPopulator.SeededData seeded;

    @BeforeEach
    void setUp() {
        TestPopulator.cleanup(emf);
        seeded = TestPopulator.populate(emf);
        journalDAO = new JournalDAO(emf);
    }

    @AfterEach
    void tearDown() {
        TestPopulator.cleanup(emf);
    }

    private Journal newJournal(User user, String title) {
        return Journal.builder().title(title).subtitle("sub").journalType(JournalType.DREAM).user(user).build();
    }

    @Test
    void createSetsDatesDefaultsAndEntryAmount() {
        Journal journal = newJournal(seeded.user1(), "Dream journal");
        journal.addEntry(JournalEntry.builder().title("Flying").content("I could fly").mood(Mood.GOOD).build());
        journal.addEntry(JournalEntry.builder().title("Falling").content("I fell").build());

        Journal created = journalDAO.create(journal);
        Journal fetched = journalDAO.getById(created.getId());

        assertThat(fetched.getTitle(), is("Dream journal"));
        assertThat(fetched.getVisibility(), is(Visibility.PRIVATE));
        assertThat(fetched.getJournalType(), is(JournalType.DREAM));
        assertThat(fetched.getCreatedAt(), is(LocalDate.now()));
        assertThat(fetched.getEntryAmount(), is(2));
        assertThat(fetched.getEntries(), hasSize(2));
        // entryDate defaults to today
        assertThat(fetched.getEntries().get(0).getEntryDate(), is(LocalDate.now()));
    }

    @Test
    void journalTypeDefaultsToOther() {
        Journal journal = Journal.builder().title("x").subtitle("y").user(seeded.user1()).build();
        Journal fetched = journalDAO.getById(journalDAO.create(journal).getId());
        assertThat(fetched.getJournalType(), is(JournalType.OTHER));
    }

    @Test
    void entriesAreReturnedNewestFirst() {
        Journal journal = newJournal(seeded.user1(), "Life");
        journal.addEntry(JournalEntry.builder().title("old").content("c").entryDate(LocalDate.of(2024, 1, 1)).build());
        journal.addEntry(JournalEntry.builder().title("new").content("c").entryDate(LocalDate.of(2026, 1, 1)).build());

        Journal fetched = journalDAO.getById(journalDAO.create(journal).getId());

        assertThat(fetched.getEntries().get(0).getTitle(), is("new"));
        assertThat(fetched.getEntries().get(1).getTitle(), is("old"));
    }

    @Test
    void getAllByUserIdOnlyReturnsOwnJournals() {
        journalDAO.create(newJournal(seeded.user1(), "Mine"));
        journalDAO.create(newJournal(seeded.user2(), "Not mine"));

        List<Journal> mine = journalDAO.getAllByUserId(seeded.user1().getId());

        assertThat(mine, hasSize(1));
        assertThat(mine.get(0).getTitle(), is("Mine"));
    }

    @Test
    void removingAnEntryDeletesItAndUpdatesAmount() {
        Journal journal = newJournal(seeded.user1(), "Life");
        journal.addEntry(JournalEntry.builder().title("a").content("c").build());
        journal.addEntry(JournalEntry.builder().title("b").content("c").build());
        Journal created = journalDAO.create(journal);

        Journal loaded = journalDAO.getById(created.getId());
        loaded.removeEntry(loaded.getEntries().get(0));
        journalDAO.update(loaded);

        Journal fetched = journalDAO.getById(created.getId());
        assertThat(fetched.getEntries(), hasSize(1));
        assertThat(fetched.getEntryAmount(), is(1));
    }

    @Test
    void deleteJournalAlsoDeletesEntries() {
        Journal journal = newJournal(seeded.user1(), "Life");
        journal.addEntry(JournalEntry.builder().title("a").content("c").build());
        Journal created = journalDAO.create(journal);

        journalDAO.delete(created.getId());

        assertThat(journalDAO.getAllByUserId(seeded.user1().getId()), is(empty()));
    }
}
