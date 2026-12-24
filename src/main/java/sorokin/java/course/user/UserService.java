package sorokin.java.course.user;

import org.hibernate.Session;
import org.hibernate.SessionFactory;
import org.springframework.stereotype.Component;
import sorokin.java.course.SessionHelper;
import sorokin.java.course.TransactionHelper;
import sorokin.java.course.account.Account;
import sorokin.java.course.account.AccountService;
import sorokin.java.course.user.User;

import java.util.*;

@Component
public class UserService {
    private final SessionHelper sessionHelper;
    private final TransactionHelper transactionHelper;
    private final AccountService accountService;

    public UserService(SessionHelper sessionHelper,
                       TransactionHelper transactionHelper,
                       AccountService accountService) {
        this.sessionHelper = sessionHelper;
        this.transactionHelper = transactionHelper;
        this.accountService = accountService;
    }

    public User createUser(String login) {
        String normalizedLogin = validateLogin(login);
        return transactionHelper.executeInTransaction(s -> {
            User user = new User(normalizedLogin);
            s.persist(user);
            user.addAccount(accountService.createAccount(user, s));
            return user;
        });
    }

    public User findUserById(Integer id) {
        if (id == null || id <= 0) {
            throw new IllegalArgumentException("user id must be > 0");
        }
        User user = sessionHelper.startInSession(s -> {
            return s.createQuery("""
                            SELECT u From users u
                                LEFT JOIN FETCH u.accountList
                                WHERE u.id = :id
                            """, User.class)
                    .setParameter("id", id)
                    .getSingleResultOrNull();
        });
        if (user == null) {
            throw new IllegalArgumentException("No such user with id=%s".formatted(id));
        }
        return user;
    }

    public List<User> findAll() {
        return sessionHelper.startInSession(s -> {
            return s.createQuery("SELECT u FROM users u LEFT JOIN FETCH u.accountList", User.class).list();
        });

    }

    private String validateLogin(String login) {
        if (login == null || login.isBlank()) {
            throw new IllegalArgumentException("login must not be blank");
        }
        return login.trim();
    }
}
