package app.mappers;

import app.dtos.journal.JournalEntryRequestDTO;
import app.dtos.journal.JournalEntryResponseDTO;
import app.dtos.journal.JournalRequestDTO;
import app.dtos.journal.JournalResponseDTO;
import app.entities.Journal;
import app.entities.JournalEntry;
import app.entities.User;

import java.util.Collections;
import java.util.List;

public class JournalMapper {

    public Journal toEntity(JournalRequestDTO dto, User user) {
        return Journal.builder()
                .title(dto.title())
                .subtitle(dto.subtitle())
                .journalType(dto.journalType())
                .visibility(dto.visibility())
                .user(user)
                .build();
    }

    public JournalEntry toEntryEntity(JournalEntryRequestDTO dto) {
        return JournalEntry.builder()
                .title(dto.title())
                .content(dto.content())
                .entryDate(dto.entryDate())
                .mood(dto.mood())
                .build();
    }

    public JournalEntryResponseDTO toEntryResponseDTO(JournalEntry entry) {
        return new JournalEntryResponseDTO(
                entry.getId(),
                entry.getTitle(),
                entry.getContent(),
                entry.getEntryDate(),
                entry.getMood(),
                entry.getCreatedAt(),
                entry.getUpdatedAt()
        );
    }

    public JournalResponseDTO toResponseDTO(Journal entity) {
        List<JournalEntryResponseDTO> entryDTOs = entity.getEntries() == null ? Collections.emptyList() :
                entity.getEntries().stream()
                        .map(this::toEntryResponseDTO)
                        .toList();

        return new JournalResponseDTO(
                entity.getId(),
                entity.getTitle(),
                entity.getSubtitle(),
                entity.getCreatedAt(),
                entity.getUpdatedAt(),
                entity.getEntryAmount(),
                entity.getJournalType(),
                entity.getVisibility(),
                entity.getImageUrl(),
                entryDTOs
        );
    }

    // For overviews: the journal without its entries (entryAmount still tells how many there are)
    public JournalResponseDTO toSummaryDTO(Journal entity) {
        return new JournalResponseDTO(
                entity.getId(),
                entity.getTitle(),
                entity.getSubtitle(),
                entity.getCreatedAt(),
                entity.getUpdatedAt(),
                entity.getEntryAmount(),
                entity.getJournalType(),
                entity.getVisibility(),
                entity.getImageUrl(),
                Collections.emptyList()
        );
    }
}
