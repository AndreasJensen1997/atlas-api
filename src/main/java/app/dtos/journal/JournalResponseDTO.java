package app.dtos.journal;

import app.enums.JournalType;
import app.enums.Visibility;

import java.time.LocalDate;
import java.util.List;

public record JournalResponseDTO(
        Integer id,
        String title,
        String subtitle,
        LocalDate createdAt,
        LocalDate updatedAt,
        Integer entryAmount,
        JournalType journalType,
        Visibility visibility,
        String imageUrl,
        List<JournalEntryResponseDTO> entries
) {
}
