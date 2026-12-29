package app.entities;

import app.enums.Mood;
import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDate;

@Entity
@NoArgsConstructor
@AllArgsConstructor
@Getter
@ToString
@Builder
public class JournalEntry {

    // ===== Fields =====

    @Id
    @GeneratedValue
    private Integer id;

    @Setter
    private String title;

    @Setter
    @Column(columnDefinition = "TEXT")
    private String content;

    // The day the entry is about (can be a different day than createdAt)
    @Setter
    private LocalDate entryDate;

    @Setter
    @Enumerated(EnumType.STRING)
    private Mood mood;

    private LocalDate createdAt;
    private LocalDate updatedAt;

    // ===== Relations =====

    // M:1
    @ManyToOne(optional = false)
    @JoinColumn(name = "journal_id", nullable = false)
    @Setter
    @ToString.Exclude
    private Journal journal;

    // ===== JPA Lifecycle Callbacks =====

    @PrePersist
    protected void onCreate() {
        createdAt = LocalDate.now();
        updatedAt = LocalDate.now();
        if (entryDate == null) {
            entryDate = LocalDate.now();
        }
    }

    @PreUpdate
    protected void onUpdate() {
        updatedAt = LocalDate.now();
    }
}
