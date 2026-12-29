package app.dtos.journal;

import app.enums.Mood;

import java.time.LocalDate;

public record JournalEntryResponseDTO(
        Integer id,
        String title,
        String content,
        LocalDate entryDate,
        Mood mood,
        LocalDate createdAt,
        LocalDate updatedAt
) {
}
