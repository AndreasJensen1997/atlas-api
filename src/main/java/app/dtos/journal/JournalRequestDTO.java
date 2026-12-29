package app.dtos.journal;

import app.enums.JournalType;
import app.enums.Visibility;

public record JournalRequestDTO(
        String title,
        String subtitle,
        JournalType journalType,
        Visibility visibility,
        String imageUrl
) {
    // Without an image
    public JournalRequestDTO(String title, String subtitle, JournalType journalType, Visibility visibility) {
        this(title, subtitle, journalType, visibility, null);
    }
}
