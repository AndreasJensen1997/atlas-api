package app.dtos.artifact;

import app.entities.ArtifactType;
import app.enums.Visibility;

import java.time.LocalDate;

public record ArtifactResponseDTO(
        Integer id,
        String title,
        String subtitle,
        String content,
        LocalDate createdAt,
        LocalDate updatedAt,
        Visibility visibility,
        ArtifactType artifactType,
        String imageUrl
) {
}
