package sorokin.java.course;

import org.hibernate.Session;
import org.hibernate.SessionFactory;
import org.hibernate.Transaction;
import org.springframework.stereotype.Component;

import java.util.function.Consumer;
import java.util.function.Function;

@Component
public class TransactionHelper {
    private final SessionHelper sessionHelper;

    public TransactionHelper(SessionHelper sessionHelper) {
        this.sessionHelper = sessionHelper;
    }

    public void executeInTransaction(Consumer<Session> action) {
        executeInTransaction(session -> {
            action.accept(session);
            return null;
        });
    }

    public <T> T executeInTransaction(Function<Session, T> action){
        return sessionHelper.startInSession(session -> {
            Transaction transaction = null;
            try{
                transaction = session.getTransaction();
                transaction.begin();
                T actionResult =  action.apply(session);
                transaction.commit();
                return actionResult;
            }catch(Exception e){
                if(transaction != null && transaction.isActive()){
                    transaction.rollback();
                }
                throw e;
            }
        });

    }
}
