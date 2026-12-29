package app.services;

import app.daos.userOwned.JournalDAO;
import app.dtos.journal.JournalEntryRequestDTO;
import app.dtos.journal.JournalRequestDTO;
import app.entities.Journal;
import app.entities.JournalEntry;
import app.entities.User;
import app.exceptions.ApiException;
import app.mappers.JournalMapper;
import io.javalin.http.HttpStatus;

import java.util.List;

public class JournalService {

    // ===== Dependencies =====

    private final JournalDAO journalDAO;
    private final UserService userService;
    private final JournalMapper journalMapper;
    private final ImageService imageService;

    // ===== Constructor =====

    public JournalService(JournalDAO journalDAO, UserService userService, JournalMapper journalMapper, ImageService imageService) {
        this.journalDAO = journalDAO;
        this.userService = userService;
        this.journalMapper = journalMapper;
        this.imageService = imageService;
    }

    // ===== Create =====

    public Journal createJournal(JournalRequestDTO dto, int userId) {
        User owner = userService.getById(userId);
        Journal newJournal = journalMapper.toEntity(dto, owner);
        newJournal.setImageUrl(imageService.validateOwnedUrl(dto.imageUrl(), userId));

        return journalDAO.create(newJournal);
    }

    // ===== Read =====

    public Journal getById(Integer journalId, int userId) {
        Journal journal = journalDAO.getById(journalId);

        if (!journal.getUser().getId().equals(userId)) {
            throw new ApiException(HttpStatus.NOT_FOUND, "Journal not found with ID: " + journalId);
        }
        return journal;
    }

    public List<Journal> getAllById(int userId) {
        return journalDAO.getAllByUserId(userId);
    }

    public Journal getRandom(Integer userId) {
        Journal randomJournal = journalDAO.getRandomByUserId(userId);

        if (randomJournal == null) {
            throw new ApiException(HttpStatus.NOT_FOUND, "No journals were found");
        }
        return randomJournal;
    }

    // ===== Update =====

    public Journal update(Integer journalId, JournalRequestDTO dto, int userId) {
        Journal journal = getById(journalId, userId);

        String oldImageUrl = journal.getImageUrl();
        String newImageUrl = imageService.validateOwnedUrl(dto.imageUrl(), userId);

        journal.setTitle(dto.title());
        journal.setSubtitle(dto.subtitle());
        journal.setJournalType(dto.journalType());
        journal.setVisibility(dto.visibility());
        journal.setImageUrl(newImageUrl);
        journal.setDefaults();

        Journal updated = journalDAO.update(journal);

        // The image was replaced or removed: the old file is no longer used by anything
        if (oldImageUrl != null && !oldImageUrl.equals(newImageUrl)) {
            imageService.deleteQuietly(oldImageUrl);
        }
        return updated;
    }

    // ===== Entries =====

    public Journal addEntry(Integer journalId, JournalEntryRequestDTO dto, int userId) {
        Journal journal = getById(journalId, userId);

        journal.addEntry(journalMapper.toEntryEntity(dto));
        journal.touch();
        return journalDAO.update(journal);
    }

    public Journal updateEntry(Integer journalId, Integer entryId, JournalEntryRequestDTO dto, int userId) {
        Journal journal = getById(journalId, userId);
        JournalEntry entry = findEntry(journal, entryId);

        entry.setTitle(dto.title());
        entry.setContent(dto.content());
        entry.setEntryDate(dto.entryDate() != null ? dto.entryDate() : entry.getEntryDate());
        entry.setMood(dto.mood());
        journal.touch();
        return journalDAO.update(journal);
    }

    public Journal removeEntry(Integer journalId, Integer entryId, int userId) {
        Journal journal = getById(journalId, userId);
        JournalEntry entry = findEntry(journal, entryId);

        journal.removeEntry(entry);
        journal.touch();
        return journalDAO.update(journal);
    }

    private JournalEntry findEntry(Journal journal, Integer entryId) {
        return journal.getEntries().stream()
                .filter(e -> e.getId().equals(entryId))
                .findFirst()
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Entry not found in this journal with ID: " + entryId));
    }

    // ===== Delete =====

    public void delete(Integer journalId, int userId) {
        Journal journal = getById(journalId, userId);

        journalDAO.delete(journal.getId());
        imageService.deleteQuietly(journal.getImageUrl());
    }
}
