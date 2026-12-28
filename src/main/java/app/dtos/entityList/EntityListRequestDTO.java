package app.dtos.entityList;

import app.enums.Visibility;

import java.time.LocalDate;
import java.util.List;

public record EntityListRequestDTO(
        String title,
        String subtitle,
        Visibility visibility,
        List<String> items,
        String imageUrl
) {
    // Without an image
    public EntityListRequestDTO(String title, String subtitle, Visibility visibility, List<String> items) {
        this(title, subtitle, visibility, items, null);
    }
}
