package app.dtos.user;

// name and email are required to keep their old value if left out.
// The profile fields are optional: null = leave unchanged, "" = clear the field.
public record UserUpdateDTO(
        String name,
        String email,
        String birthDate,   // "yyyy-MM-dd". "" clears it
        String bornAt,
        String residence,
        String education,
        String occupation,
        String bio,
        String imageUrl
) {
    // Only name and email (used by the older tests and callers)
    public UserUpdateDTO(String name, String email) {
        this(name, email, null, null, null, null, null, null, null);
    }
}
