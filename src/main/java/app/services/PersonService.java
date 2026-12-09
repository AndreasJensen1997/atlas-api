package app.services;

import app.daos.userOwned.PersonDAO;
import app.dtos.person.PersonRequestDTO;
import app.entities.Person;
import app.entities.User;
import app.exceptions.ApiException;
import app.mappers.PersonMapper;
import io.javalin.http.HttpStatus;

import java.util.List;

public class PersonService {

    // ===== Dependencies =====

    private final PersonDAO personDAO;
    private final UserService userService;
    private final PersonMapper personMapper;
    private final ImageService imageService;

    // ===== Constructor =====

    public PersonService(PersonDAO personDAO, UserService userService, PersonMapper personMapper,
                         ImageService imageService) {
        this.personDAO = personDAO;
        this.userService = userService;
        this.personMapper = personMapper;
        this.imageService = imageService;
    }

    // ===== Create =====

    public Person createPerson(PersonRequestDTO dto, int userId) {
        String imageUrl = imageService.validateOwnedUrl(dto.imageUrl(), userId);

        User owner = userService.getById(userId);
        Person newPerson = personMapper.toEntity(dto, owner);
        newPerson.setImageUrl(imageUrl);

        return personDAO.create(newPerson);
    }

    // ===== Read =====

    public Person getById(Integer personId, int userId) {
        Person person = personDAO.getById(personId);

        if (!person.getUser().getId().equals(userId)) {
            throw new ApiException(HttpStatus.NOT_FOUND, "Person not found with ID: " + personId);
        }
        return person;
    }

    public List<Person> getAllById(int userId) {
        return personDAO.getAllByUserId(userId);
    }

    public Person getRandom(Integer userId) {
        Person randomPerson = personDAO.getRandomByUserId(userId);

        if (randomPerson == null) {
            throw new ApiException(HttpStatus.NOT_FOUND, "No people were found");
        }

        return randomPerson;
    }

    // ===== Update =====

    public Person update(Integer personId, PersonRequestDTO dto, int userId) {
        Person person = getById(personId,userId);

        String oldImageUrl = person.getImageUrl();
        String newImageUrl = imageService.validateOwnedUrl(dto.imageUrl(), userId);

        person.setName(dto.name());
        person.setSubtitle(dto.subtitle());
        person.setContent(dto.content());
        person.setRelation(dto.relation());
        person.setVisibility(dto.visibility());
        person.setImageUrl(newImageUrl);

        Person updated = personDAO.update(person);

        // The image was replaced or removed: the old file is no longer used by anything
        if (oldImageUrl != null && !oldImageUrl.equals(newImageUrl)) {
            imageService.deleteQuietly(oldImageUrl);
        }
        return updated;
    }

    // ===== Delete =====

    public void delete(Integer personId, int userId) {
        Person person = getById(personId, userId);
        personDAO.delete(person.getId());
        imageService.deleteQuietly(person.getImageUrl());
    }
}