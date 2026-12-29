package app.daos.userOwned;

import app.daos.generics.UserOwnedDAO;
import app.entities.Journal;
import jakarta.persistence.EntityManagerFactory;

public class JournalDAO extends UserOwnedDAO<Journal, Integer> {

    // ===== Constructor =====

    public JournalDAO(EntityManagerFactory emf) {
        super(emf, Journal.class);
    }
}
