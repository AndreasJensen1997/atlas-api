package app.dtos.user;

public record UserResponseDTO(
        Integer id,
        String name,
        String email,
        String role,
        String birthDate,   // "yyyy-MM-dd" as text, so it is never sent as an array
        String bornAt,
        String residence,
        String education,
        String occupation,
        String bio,
        String imageUrl
) {}
