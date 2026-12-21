package app.dtos.user;

public record UserResponseDTO(
        Integer id,
        String name,
        String email,
        String role,
        String bornAt,
        String residence,
        String education,
        String occupation,
        String bio,
        String imageUrl
) {}
