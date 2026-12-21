package app.services;

import app.daos.user.UserDAO;
import app.dtos.user.LoginRequestDTO;
import app.dtos.user.RegisterRequestDTO;
import app.dtos.user.UserUpdateDTO;
import app.entities.User;
import app.exceptions.ApiException;
import app.mappers.UserMapper;
import app.utils.validation.UserValidator;
import org.mindrot.jbcrypt.BCrypt;
import io.javalin.http.HttpStatus;
import java.time.LocalDate;
import java.util.List;

public class UserService {

    // ===== Dependencies =====

    private final UserDAO userDao;

    // ===== Constructor =====

    public UserService(UserDAO userDao) {
        this.userDao = userDao;
    }

    // ===== Register =====

    public User registerUser(RegisterRequestDTO dto) {
        List<String> validationErrors = UserValidator.validateRegistration(dto);

        if (!validationErrors.isEmpty()) {
            throw new IllegalArgumentException(String.join(", ", validationErrors));
        }

        String email = User.normalize(dto.email());

        if (userDao.getUserByEmail(email) != null) {
            throw new ApiException(HttpStatus.CONFLICT, "An account with this email already exists.");
        }

        String hashedPassword = BCrypt.hashpw(dto.password(), BCrypt.gensalt());
        User newUser = UserMapper.toEntity(dto, hashedPassword);

        return userDao.create(newUser);
    }

    // ===== Login =====

    public User login(LoginRequestDTO loginRequestDTO) {

        if (loginRequestDTO.email() == null || loginRequestDTO.password() == null) {
            throw new IllegalArgumentException("Email and password must be provided.");
        }

        User user = userDao.getUserByEmail(User.normalize(loginRequestDTO.email()));

        if (user == null) {
            throw new IllegalArgumentException("Invalid email or password.");
        }

        boolean isPasswordCorrect = BCrypt.checkpw(loginRequestDTO.password(), user.getPassword());

        if (!isPasswordCorrect) {
            throw new IllegalArgumentException("Invalid email or password.");
        }

        return user;
    }

    // ===== Read =====

    public User getById(Integer id) {
        if (id == null) {
            throw new IllegalArgumentException("User id  must be provided.");
        }

        User user = userDao.getById(id);

        if (user == null) {
            throw new IllegalArgumentException("No user was found attached to this email");
        }

        return user;
    }

    public List<User> getAll() {
        return userDao.getAll();
    }

    // ===== Update =====

    public User update(Integer userId, UserUpdateDTO dto) {
        List<String> validationErrors = UserValidator.validateProfile(dto);
        if (!validationErrors.isEmpty()) {
            throw new IllegalArgumentException(String.join(", ", validationErrors));
        }

        User user = getById(userId);

        if (dto.email() != null && !dto.email().isBlank()) {
            String normalized = User.normalize(dto.email());
            User existing = userDao.getUserByEmail(normalized);
            if (existing != null && !existing.getId().equals(userId)) {
                throw new ApiException(HttpStatus.CONFLICT, "An account with this email already exists.");
            }
            user.setEmail(normalized);
        }
        if (dto.name() != null && !dto.name().isBlank()) {
            user.setName(dto.name());
        }

        // Optional profile fields: null = unchanged, blank = cleared
        if (dto.birthDate() != null) {
            user.setBirthDate(dto.birthDate().isBlank() ? null : LocalDate.parse(dto.birthDate().trim()));
        }
        if (dto.bornAt() != null)     user.setBornAt(cleanOptional(dto.bornAt()));
        if (dto.residence() != null)  user.setResidence(cleanOptional(dto.residence()));
        if (dto.education() != null)  user.setEducation(cleanOptional(dto.education()));
        if (dto.occupation() != null) user.setOccupation(cleanOptional(dto.occupation()));
        if (dto.bio() != null)        user.setBio(cleanOptional(dto.bio()));
        if (dto.imageUrl() != null)   user.setImageUrl(cleanOptional(dto.imageUrl()));

        return userDao.update(user);
    }

    // Trims the text. An empty text becomes null, so "no value" is always stored the same way.
    private String cleanOptional(String value) {
        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }

    // ===== Delete =====

    public void delete(Integer id) {
        User user = getById(id);
        userDao.delete(user.getId());
    }
}