package app.entities;

import app.enums.JournalType;
import app.enums.Visibility;
import jakarta.persistence.*;
import lombok.*;
import org.hibernate.proxy.HibernateProxy;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

@Entity
@NoArgsConstructor
@AllArgsConstructor
@Getter
@ToString
@Builder
public class Journal {

    // ===== Fields =====

    @Id
    @GeneratedValue
    private Integer id;

    @Setter
    private String title;
    @Setter
    private String subtitle;
    private LocalDate createdAt;
    private LocalDate updatedAt;
    private int entryAmount;

    // URL of an uploaded image, e.g. /uploads/12/<uuid>.png (the file itself lives on disk)
    @Setter
    private String imageUrl;

    @Setter
    @Enumerated(EnumType.STRING)
    private JournalType journalType;

    @Setter
    @Enumerated(EnumType.STRING)
    private Visibility visibility;

    // ===== Relations =====

    // M:1
    @ManyToOne(optional = false)
    @JoinColumn(name = "user_id", nullable = false)
    @Setter
    private User user;

    // 1:M, newest entry first
    @OneToMany(mappedBy = "journal", cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.EAGER)
    @OrderBy("entryDate DESC, id DESC")
    @Builder.Default
    @ToString.Exclude
    private List<JournalEntry> entries = new ArrayList<>();


    // ===== JPA Lifecycle Callbacks =====

    @PrePersist
    protected void onCreate() {
        createdAt = LocalDate.now();
        updatedAt = LocalDate.now();
        calculateEntryAmount();
        setDefaults();
    }

    @PreUpdate
    protected void onUpdate() {
        updatedAt = LocalDate.now();
        calculateEntryAmount();
    }

    public void calculateEntryAmount() {
        this.entryAmount = entries == null ? 0 : entries.size();
    }

    public void setDefaults() {
        if (this.visibility == null) {
            this.visibility = Visibility.PRIVATE;
        }
        if (this.journalType == null) {
            this.journalType = JournalType.OTHER;
        }
    }

    // Marks the journal as changed today, e.g. when an entry inside it was edited
    public void touch() {
        this.updatedAt = LocalDate.now();
    }

    // ===== Relationship Helper Methods =====

    public void addEntry(JournalEntry entry) {
        entries.add(entry);
        entry.setJournal(this);
        calculateEntryAmount();
    }

    public void removeEntry(JournalEntry entry) {
        entries.remove(entry);
        entry.setJournal(null);
        calculateEntryAmount();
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
        Journal journal = (Journal) o;
        return getId() != null && Objects.equals(getId(), journal.getId());
    }

    @Override
    public final int hashCode() {
        return this instanceof HibernateProxy ? ((HibernateProxy) this).getHibernateLazyInitializer()
                .getPersistentClass()
                .hashCode() : getClass().hashCode();
    }
}
