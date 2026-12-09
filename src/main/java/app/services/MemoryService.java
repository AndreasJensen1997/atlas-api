package app.services;

import app.daos.userOwned.MemoryDAO;
import app.dtos.memory.MemoryRequestDTO;
import app.entities.Memory;
import app.entities.User;
import app.exceptions.ApiException;
import app.mappers.MemoryMapper;
import io.javalin.http.HttpStatus;


import java.util.List;

public class MemoryService {

    // ===== Dependencies =====

    private final MemoryDAO memoryDAO;
    private final UserService userService;
    private final MemoryMapper memoryMapper;
    private final ImageService imageService;

    // ===== Constructor =====

    public MemoryService(MemoryDAO memoryDAO, UserService userService, MemoryMapper memoryMapper,
                         ImageService imageService) {
        this.memoryDAO = memoryDAO;
        this.userService = userService;
        this.memoryMapper = memoryMapper;
        this.imageService = imageService;
    }

    // ===== Create =====

    public Memory createMemory(MemoryRequestDTO dto, int userId) {
        String imageUrl = imageService.validateOwnedUrl(dto.imageUrl(), userId);

        User owner = userService.getById(userId);
        Memory newMemory = memoryMapper.toEntity(dto, owner);
        newMemory.setImageUrl(imageUrl);
        return memoryDAO.create(newMemory);
    }

    // ===== Read =====

    public Memory getById(Integer memoryId, int userId) {
        Memory memory = memoryDAO.getById(memoryId);

        if (!memory.getUser().getId().equals(userId)) {
            throw new ApiException(HttpStatus.NOT_FOUND, "Memory not found with ID: " + memoryId);
        }
        return memory;
    }

    public List<Memory> getAllById(int userId) {
        return memoryDAO.getAllByUserId(userId);
    }

    public Memory getRandom(Integer userId) {
        Memory randomMemory = memoryDAO.getRandomByUserId(userId);

        if (randomMemory == null) {
            throw new ApiException(HttpStatus.NOT_FOUND, "No memories were found");
        }

        return randomMemory;
    }

    // ===== Update =====

    public Memory update(Integer memoryId, MemoryRequestDTO dto, int userId) {
        Memory memory = getById(memoryId, userId);

        String oldImageUrl = memory.getImageUrl();
        String newImageUrl = imageService.validateOwnedUrl(dto.imageUrl(), userId);

        memory.setTitle(dto.title());
        memory.setSubtitle(dto.subtitle());
        memory.setContent(dto.content());
        memory.setDate(dto.date());
        memory.setVisibility(dto.visibility());
        memory.setImageUrl(newImageUrl);

        Memory updated = memoryDAO.update(memory);

        // The image was replaced or removed: the old file is no longer used by anything
        if (oldImageUrl != null && !oldImageUrl.equals(newImageUrl)) {
            imageService.deleteQuietly(oldImageUrl);
        }
        return updated;
    }

    // ===== Delete =====

    public void delete(Integer memoryId, int userId) {
        Memory memory = getById(memoryId, userId);
        memoryDAO.delete(memory.getId());
        imageService.deleteQuietly(memory.getImageUrl());
    }
}