package app.services;

import app.daos.userOwned.EntityListDAO;
import app.dtos.entityList.EntityListRequestDTO;
import app.entities.EntityList;
import app.entities.EntityListItem;
import app.entities.User;
import app.exceptions.ApiException;
import app.mappers.EntityListMapper;
import io.javalin.http.HttpStatus;


import java.util.List;

public class EntityListService {

    // ===== Dependencies =====

    EntityListDAO entityListDAO;
    UserService userService;
    EntityListMapper entityListMapper;
    ImageService imageService;

    // ===== Constructor =====

    public EntityListService(EntityListDAO entityListDAO, UserService userService, EntityListMapper entityListMapper, ImageService imageService) {
        this.entityListDAO = entityListDAO;
        this.userService = userService;
        this.entityListMapper = entityListMapper;
        this.imageService = imageService;
    }

    // ===== Create =====

    public EntityList createEntityList(EntityListRequestDTO dto, int userId) {
        User owner = userService.getById(userId);
        EntityList newEntityList = entityListMapper.toEntity(dto, owner);
        newEntityList.setImageUrl(imageService.validateOwnedUrl(dto.imageUrl(), userId));

        return entityListDAO.create(newEntityList);
    }

    // ===== Read =====

    public EntityList getById(Integer entityListId, int userId) {
        EntityList entityList = entityListDAO.getById(entityListId);

        if (!entityList.getUser().getId().equals(userId)) {
            throw new ApiException(HttpStatus.NOT_FOUND, "List not found with ID: " + entityListId);
        }
        return entityList;
    }

    public List<EntityList> getAllById(int userId) {

        return entityListDAO.getAllByUserId(userId);
    }

    public EntityList getRandom(Integer userId) {

        EntityList randomEntityList = entityListDAO.getRandomByUserId(userId);

        if (randomEntityList == null) {
            throw new ApiException(HttpStatus.NOT_FOUND, "No list were found");
        }

        return randomEntityList;
    }

    // ===== Update =====

    public EntityList update(Integer entityListId, EntityListRequestDTO dto, int userId) {
        EntityList entityList = getById(entityListId, userId);

        String oldImageUrl = entityList.getImageUrl();
        String newImageUrl = imageService.validateOwnedUrl(dto.imageUrl(), userId);

        entityList.setTitle(dto.title());
        entityList.setSubtitle(dto.subtitle());
        entityList.setVisibility(dto.visibility());
        entityList.setImageUrl(newImageUrl);

        if (dto.items() != null) {
            entityList.clearAllItems();

            for (String itemText : dto.items()) {
                EntityListItem newItem = EntityListItem.builder()
                        .text(itemText)
                        .build();
                entityList.addItem(newItem);
            }
        }

        EntityList updated = entityListDAO.update(entityList);

        // The image was replaced or removed: the old file is no longer used by anything
        if (oldImageUrl != null && !oldImageUrl.equals(newImageUrl)) {
            imageService.deleteQuietly(oldImageUrl);
        }
        return updated;
    }

    public EntityList addItemToList(Integer entityListId, String itemText, int userId) {
        EntityList entityList = getById(entityListId, userId);

        EntityListItem item = EntityListItem.builder()
                .text(itemText)
                .build();

        entityList.addItem(item);
        return entityListDAO.update(entityList);
    }

    public EntityList removeItemFromList(Integer entityListId, Integer itemId, int userId) {
        EntityList entityList = getById(entityListId, userId);

        EntityListItem targetItem = entityList.getItems().stream()
                .filter(item -> item.getId().equals(itemId))
                .findFirst()
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Item not found in this list with ID: " + itemId));

        entityList.removeItem(targetItem);
        return entityListDAO.update(entityList);

    }

    // ===== Delete =====

    public void delete(Integer entityListId, int userId) {
        EntityList entityList = getById(entityListId, userId);

        entityListDAO.delete(entityList.getId());
        imageService.deleteQuietly(entityList.getImageUrl());
    }
}
