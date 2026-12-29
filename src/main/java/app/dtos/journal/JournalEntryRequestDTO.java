package app.dtos.journal;

import app.enums.Mood;

import java.time.LocalDate;

public record JournalEntryRequestDTO(
        String title,
        String content,
        LocalDate entryDate,
        Mood mood
) {
}
