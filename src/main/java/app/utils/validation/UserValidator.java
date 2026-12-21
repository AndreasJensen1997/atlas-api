package app.utils.validation;

import app.dtos.user.RegisterRequestDTO;
import app.dtos.user.UserUpdateDTO;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.List;

public class UserValidator {


    public static List<String> validateRegistration(RegisterRequestDTO dto) {

        List<String> errors = new ArrayList<>();

        if (dto == null) {
            errors.add("Registration data cannot be null");
            return errors;
        }

        // 1. Name validation
        if (dto.name() == null || dto.name().isBlank()) {
            errors.add("Name needs to be filled");
        }

        // 2. Email validation
        if (dto.email() == null || dto.email().isBlank()) {
            errors.add("Email needs to be filled");
        } else {
            String emailRegex = "^[A-Za-z0-9+_.-]+@[A-Za-z0-9.-]+$";
            if (!dto.email().matches(emailRegex)) {
                errors.add("Email should contain @ and .");
            }
        }

        // 3. Password validation
        String password = dto.password();
        if (password == null || password.isBlank()) {
            errors.add("password needs to be filled");
        } else {
            if (password.length() < 8) {
                errors.add("Password is to short(min. 8 characters)");
            }
            if (!password.chars().anyMatch(Character::isDigit)) {
                errors.add("Password must contain at least one number");
            }
            if (!password.chars().anyMatch(c -> !Character.isLetterOrDigit(c))) {
                errors.add("Password must contain at least one special character");
            }
        }

        // 4. Password match validation
        if (dto.passwordCheck() == null || !dto.passwordCheck().equals(password)) {
            errors.add("Passwords must match");
        }

        return errors;
    }

    // ===== Profile =====

    private static final int MAX_FIELD_LENGTH = 100;
    private static final int MAX_BIO_LENGTH = 500;

    public static List<String> validateProfile(UserUpdateDTO dto) {
        List<String> errors = new ArrayList<>();

        if (dto == null) {
            errors.add("Update data cannot be null");
            return errors;
        }

        if (dto.birthDate() != null && !dto.birthDate().isBlank()) {
            try {
                LocalDate birthDate = LocalDate.parse(dto.birthDate().trim());
                if (birthDate.isAfter(LocalDate.now())) {
                    errors.add("Birth date cannot be in the future");
                }
            } catch (DateTimeParseException e) {
                errors.add("Birth date must look like 2000-01-31");
            }
        }

        checkLength(errors, "Born at", dto.bornAt(), MAX_FIELD_LENGTH);
        checkLength(errors, "Residence", dto.residence(), MAX_FIELD_LENGTH);
        checkLength(errors, "Education", dto.education(), MAX_FIELD_LENGTH);
        checkLength(errors, "Occupation", dto.occupation(), MAX_FIELD_LENGTH);
        checkLength(errors, "Bio", dto.bio(), MAX_BIO_LENGTH);

        return errors;
    }

    private static void checkLength(List<String> errors, String label, String value, int max) {
        if (value != null && value.length() > max) {
            errors.add(label + " is too long (max. " + max + " characters)");
        }
    }
}
