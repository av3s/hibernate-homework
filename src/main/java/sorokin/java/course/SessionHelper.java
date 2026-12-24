package sorokin.java.course;

import org.hibernate.Session;
import org.hibernate.SessionFactory;
import org.springframework.stereotype.Component;

import java.util.function.Consumer;
import java.util.function.Function;

@Component
public class SessionHelper {
    private final SessionFactory sessionFactory;

    public SessionHelper(SessionFactory sessionFactory) {
        this.sessionFactory = sessionFactory;
    }

    public void startInSession(Consumer<Session> action) {
        try(Session session = sessionFactory.openSession()){
            action.accept(session);

        }
    }

    public <T> T startInSession(Function<Session, T> action) {
        try (Session session = sessionFactory.openSession()) {
           return action.apply(session);
        }
    }
}
