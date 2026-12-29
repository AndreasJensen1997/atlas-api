package app.config;

import app.entities.*;
import org.hibernate.cfg.Configuration;


final class EntityRegistry {

    private EntityRegistry() {
    }

    static void registerEntities(Configuration configuration) {
        configuration.addAnnotatedClass(User.class);
        configuration.addAnnotatedClass(Artifact.class);
        configuration.addAnnotatedClass(Chapter.class);
        configuration.addAnnotatedClass(Fragment.class);
        configuration.addAnnotatedClass(EntityList.class);
        configuration.addAnnotatedClass(EntityListItem.class);
        configuration.addAnnotatedClass(Journal.class);
        configuration.addAnnotatedClass(JournalEntry.class);
        configuration.addAnnotatedClass(Memory.class);
        configuration.addAnnotatedClass(Mention.class);
        configuration.addAnnotatedClass(ArtifactType.class);
        configuration.addAnnotatedClass(Person.class);
        configuration.addAnnotatedClass(Place.class);
        configuration.addAnnotatedClass(Story.class);
        configuration.addAnnotatedClass(TimeCapsule.class);
        configuration.addAnnotatedClass(GeminiPrompt.class);
        configuration.addAnnotatedClass(Notification.class);
        configuration.addAnnotatedClass(Devlog.class);
    }
}