package app.services;

import app.daos.userOwned.ArtifactDAO;
import app.dtos.artifact.ArtifactRequestDTO;
import app.entities.Artifact;
import app.entities.ArtifactType;
import app.entities.User;
import app.exceptions.ApiException;
import app.mappers.ArtifactMapper;
import io.javalin.http.HttpStatus;

import java.util.List;

public class ArtifactService {

    // ===== Dependencies =====

    private final ArtifactDAO artifactDAO;
    private final UserService userService;
    private final ArtifactTypeService artifactTypeService;
    private final ArtifactMapper artifactMapper;
    private final ImageService imageService;

    // ===== Constructor =====

    public ArtifactService(ArtifactDAO artifactDAO, UserService userService,ArtifactTypeService artifactTypeService, ArtifactMapper artifactMapper,
                         ImageService imageService) {
        this.artifactDAO = artifactDAO;
        this.userService = userService;
        this.artifactTypeService = artifactTypeService;
        this.artifactMapper = artifactMapper;
        this.imageService = imageService;
    }

    // ===== Create =====

    public Artifact createArtifact(ArtifactRequestDTO dto, int userId) {
        String imageUrl = imageService.validateOwnedUrl(dto.imageUrl(), userId);

        User owner = userService.getById(userId);
        ArtifactType resolvedType = artifactTypeService.resolveArtifactType(dto.artifactType(), owner);
        Artifact newArtifact = artifactMapper.toEntity(dto, owner);
        newArtifact.setImageUrl(imageUrl);
        newArtifact.setArtifactType(resolvedType);

        return artifactDAO.create(newArtifact);
    }

    // ===== Read =====

    public Artifact getById(Integer artifactId, int userId) {
        Artifact artifact = artifactDAO.getById(artifactId);

        if (!artifact.getUser().getId().equals(userId)) {
            throw new ApiException(HttpStatus.NOT_FOUND, "Artifact not found with ID: " + artifactId);
        }
        return artifact;
    }

    public List<Artifact> getAllById(int userId) {
        return artifactDAO.getAllByUserId(userId);
    }

    public Artifact getRandom(Integer userId) {
        Artifact randomArtifact = artifactDAO.getRandomByUserId(userId);

        if (randomArtifact == null) {
            throw new ApiException(HttpStatus.NOT_FOUND, "No artifact were found");
        }

        return randomArtifact;
    }

    // ===== Update =====

    public Artifact update(Integer artifactId, ArtifactRequestDTO dto, int userId) {
        Artifact artifact = getById(artifactId, userId);

        String oldImageUrl = artifact.getImageUrl();
        String newImageUrl = imageService.validateOwnedUrl(dto.imageUrl(), userId);

        artifact.setTitle(dto.title());
        artifact.setSubtitle(dto.subtitle());
        artifact.setContent(dto.content());
        artifact.setVisibility(dto.visibility());
        artifact.setImageUrl(newImageUrl);

        if (dto.artifactType() != null) {
            artifact.setArtifactType(artifactTypeService.resolveArtifactType(dto.artifactType(), artifact.getUser()));
        }

        Artifact updated = artifactDAO.update(artifact);

        // The image was replaced or removed: the old file is no longer used by anything
        if (oldImageUrl != null && !oldImageUrl.equals(newImageUrl)) {
            imageService.deleteQuietly(oldImageUrl);
        }
        return updated;
    }

    // ===== Delete =====

    public void delete(Integer artifactId, int userId) {
        Artifact artifact = getById(artifactId, userId);

        artifactDAO.delete(artifact.getId());
        imageService.deleteQuietly(artifact.getImageUrl());
    }
}