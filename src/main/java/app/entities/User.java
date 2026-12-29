package app.entities;

import app.enums.Role;
import jakarta.persistence.*;
import lombok.*;
import org.hibernate.proxy.HibernateProxy;

import java.time.LocalDate;
import java.util.HashSet;
import java.util.Locale;
import java.util.Objects;
import java.util.Set;

@Entity
@NoArgsConstructor
@AllArgsConstructor
@Getter
@ToString
@Builder
@Table(name = "users")
public class User {

    // ===== Fields =====

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer id;

    @Setter
    private String name;

    @Setter
    @Enumerated(EnumType.STRING)
    private Role role;

    @Setter
    @Column(unique = true)
    private String email;

    @ToString.Exclude
    private String password;

    // ===== Profile (all optional, filled in from the edit page) =====

    @Setter
    private LocalDate birthDate;  // date of birth, e.g. 1997-05-14

    @Setter
    private String bornAt;        // where you were born, e.g. "Aarhus, Denmark"

    @Setter
    private String residence;     // where you live now

    @Setter
    private String education;     // e.g. "Datamatiker, Cphbusiness"

    @Setter
    private String occupation;    // e.g. "Student"

    @Setter
    @Column(length = 500)
    private String bio;           // a short text about yourself

    // URL path to the profile picture, e.g. "/uploads/3/<uuid>.jpg". Null = no picture.
    @Setter
    private String imageUrl;


    // ===== Relations =====

    // 1:M
    @OneToMany(mappedBy = "user", cascade = CascadeType.ALL, orphanRemoval = true)
    @Setter
    @ToString.Exclude
    private Set<Chapter> chapters = new HashSet<>();

    @OneToMany(mappedBy = "user", cascade = CascadeType.ALL, orphanRemoval = true)
    @Setter
    @ToString.Exclude
    private Set<Memory> memories = new HashSet<>();

    @OneToMany(mappedBy = "user", cascade = CascadeType.ALL, orphanRemoval = true)
    @Setter
    @ToString.Exclude
    private Set<Story> stories = new HashSet<>();

    @OneToMany(mappedBy = "user", cascade = CascadeType.ALL, orphanRemoval = true)
    @Setter
    @ToString.Exclude
    private Set<Artifact> artifacts = new HashSet<>();

    @OneToMany(mappedBy = "user", cascade = CascadeType.ALL, orphanRemoval = true)
    @Setter
    @ToString.Exclude
    private Set<ArtifactType> artifactTypes = new HashSet<>();

    @OneToMany(mappedBy = "user", cascade = CascadeType.ALL, orphanRemoval = true)
    @Setter
    @ToString.Exclude
    private Set<Person> people = new HashSet<>();

    @OneToMany(mappedBy = "user", cascade = CascadeType.ALL, orphanRemoval = true)
    @Setter
    @ToString.Exclude
    private Set<Place> places = new HashSet<>();

    @OneToMany(mappedBy = "user", cascade = CascadeType.ALL, orphanRemoval = true)
    @Setter
    @ToString.Exclude
    private Set<EntityList> lists = new HashSet<>();

    @OneToMany(mappedBy = "user", cascade = CascadeType.ALL, orphanRemoval = true)
    @Setter
    @ToString.Exclude
    private Set<Journal> journals = new HashSet<>();

    @OneToMany(mappedBy = "user", cascade = CascadeType.ALL, orphanRemoval = true)
    @Setter
    @ToString.Exclude
    private Set<TimeCapsule> timeCapsules = new HashSet<>();

    @OneToMany(mappedBy = "user", cascade = CascadeType.ALL, orphanRemoval = true)
    @Setter
    @ToString.Exclude
    private Set<Fragment> fragments = new HashSet<>();

    @OneToMany(mappedBy = "user", cascade = CascadeType.ALL, orphanRemoval = true)
    @Setter
    @ToString.Exclude
    private Set<Devlog> devlogs = new HashSet<>();

    @OneToMany(mappedBy = "user", cascade = CascadeType.ALL, orphanRemoval = true)
    @Setter
    @ToString.Exclude
    private Set<Notification> notifications = new HashSet<>();

    @OneToMany(mappedBy = "user", cascade = CascadeType.ALL, orphanRemoval = true)
    @Setter
    @ToString.Exclude
    private Set<GeminiPrompt> geminiPrompts = new HashSet<>();

    @OneToMany(mappedBy = "user", cascade = CascadeType.ALL, orphanRemoval = true)
    @Setter
    @ToString.Exclude
    private Set<Mention> mentions = new HashSet<>();



    // ===== JPA Lifecycle Callbacks =====

    @PrePersist
    protected void onCreate() {
        normalizeEmail();
    }

    @PreUpdate
    protected void onUpdate() {
        normalizeEmail();
    }

    public static String normalize(String email) {
        return email == null ? null : email.trim().toLowerCase(Locale.ROOT);
    }

    public void normalizeEmail() {
        this.email = normalize(this.email);
    }

    // ===== Equals & HashCode =====

    @Override
    public final boolean equals(Object o) {
        if (this == o)
            return true;
        if (o == null)
            return false;
        Class<?> oEffectiveClass = o instanceof HibernateProxy ? ((HibernateProxy) o).getHibernateLazyInitializer()
                .getPersistentClass() : o.getClass();
        Class<?> thisEffectiveClass = this instanceof HibernateProxy ? ((HibernateProxy) this).getHibernateLazyInitializer()
                .getPersistentClass() : this.getClass();
        if (thisEffectiveClass != oEffectiveClass)
            return false;
        User user = (User) o;
        return getId() != null && Objects.equals(getId(), user.getId());
    }

    @Override
    public final int hashCode() {
        return this instanceof HibernateProxy ? ((HibernateProxy) this).getHibernateLazyInitializer()
                .getPersistentClass()
                .hashCode() : getClass().hashCode();


    }
}
