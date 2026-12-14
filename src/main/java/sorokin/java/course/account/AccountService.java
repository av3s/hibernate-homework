package sorokin.java.course.account;

import org.hibernate.Session;
import org.hibernate.SessionFactory;
import org.springframework.stereotype.Component;
import sorokin.java.course.SessionHelper;
import sorokin.java.course.TransactionHelper;
import sorokin.java.course.account.Account;
import sorokin.java.course.user.User;

import java.util.HashMap;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Function;

@Component
public class AccountService {
    private final SessionHelper sessionHelper;
    private final TransactionHelper transactionHelper;
    private final AccountProperties accountProperties;

    public AccountService(SessionHelper sessionHelper, TransactionHelper transactionHelper, AccountProperties accountProperties) {
        this.sessionHelper = sessionHelper;
        this.transactionHelper = transactionHelper;
        this.accountProperties = accountProperties;
    }

    public Account createAccount(User user, Session s) {
        if (user == null) {
            throw new IllegalArgumentException("user must not be null");
        }

        Account newAccount = new Account( user, accountProperties.getDefaultAmount());
        s.persist(newAccount);

        return newAccount;
    }
    public Account createAccount(User user) {
        return transactionHelper.executeInTransaction( s -> {
            return createAccount(user, s);
        });
    }

    public Optional<Account> findAccountById(Integer id) {
        return Optional.ofNullable(
                sessionHelper.startInSession(s -> {
                    return s.createQuery("SELECT a FROM accounts a WHERE a.id = :id", Account.class)
                            .setParameter("id", id)
                            .getSingleResult();
                })
        );
    }

    public List<Account> getUserAccounts(Integer userId) {
        return sessionHelper.startInSession(s ->{
           return s.createQuery("SELECT a FROM accounts a WHERE a.userId = :userId",Account.class)
                   .setParameter("userId", userId)
                   .getResultList();
        });
    }

    public void withdraw(Integer fromAccountId, Integer amount) {
        validatePositiveId(fromAccountId, "account id");
        validatePositiveAmount(amount);
        Account account = findAccountById(fromAccountId)
                .orElseThrow(() -> new IllegalArgumentException("No such account: id=%s".formatted(fromAccountId)));

        if (amount > account.getMoneyAmount()) {
            throw new IllegalArgumentException(
                    "insufficient funds on account id=%s, moneyAmount=%s, attempted withdraw=%s"
                            .formatted(account.getId(), account.getMoneyAmount(), amount)
            );
        }
        account.setMoneyAmount(account.getMoneyAmount() - amount);
    }

    public void deposit(Integer toAccountId, Integer amount) {
        validatePositiveId(toAccountId, "account id");
        validatePositiveAmount(amount);
        Account account = findAccountById(toAccountId)
                .orElseThrow(() -> new IllegalArgumentException("No such account: id=%s".formatted(toAccountId)));
        account.setMoneyAmount(account.getMoneyAmount() + amount);
    }
    public void closeAccount(Integer accountId){
        validatePositiveId(accountId, "account id");
        transactionHelper.executeInTransaction(s -> {

            Account accountToClose = s.find(Account.class, accountId);
            if (accountToClose == null)
                throw new IllegalArgumentException("No such account: id=%s".formatted(accountId));
            User user = accountToClose.getUser();
            List<Account> userAccounts = user.getAccountList();
            if (userAccounts.size() == 1){
                throw new IllegalStateException("Can't close the only one account");
            }
            var accountToTransferMoney = userAccounts.stream()
                    .filter(it -> it.getId() != accountId)
                    .min(Comparator.comparingInt(Account::getId))
                    .orElseThrow();
            var newAmount = Math.addExact(accountToTransferMoney.getMoneyAmount(), accountToClose.getMoneyAmount());
            accountToTransferMoney.setMoneyAmount(newAmount);
            userAccounts.remove(accountToClose);
        });
    }



    public void transfer(Integer fromAccountId, Integer toAccountId, Integer amount) {
        validatePositiveId(fromAccountId, "source account id");
        validatePositiveId(toAccountId, "target account id");
        validatePositiveAmount(amount);
        if (fromAccountId.compareTo(toAccountId) == 0 ) {
            throw new IllegalArgumentException("source and target account id must be different");
        }
        transactionHelper.executeInTransaction(s -> {
            Account accountFrom = s.find(Account.class, fromAccountId);
            if (accountFrom == null) {
                new IllegalArgumentException("No such account: id=%s".formatted(fromAccountId));
            }
            if (amount > accountFrom.getMoneyAmount()) {
                throw new IllegalArgumentException(
                        "insufficient funds on account id=%s, moneyAmount=%s, attempted transfer=%s"
                                .formatted(accountFrom.getId(), accountFrom.getMoneyAmount(), amount)
                );
            }

            Account accountTo = s.find(Account.class, toAccountId);
            if (accountFrom == null) {
                new IllegalArgumentException("No such account: id=%s".formatted(toAccountId));
            }

            int amountToTransfer = accountTo.getUser().getId() == accountFrom.getUser().getId()
                    ? amount
                    : (int) Math.round(amount * (1 - accountProperties.getTransferCommission()));

            accountFrom.setMoneyAmount(Math.subtractExact(accountFrom.getMoneyAmount(), amount));
            accountTo.setMoneyAmount(Math.addExact(accountTo.getMoneyAmount(), amountToTransfer));
        });
    }

    private void validatePositiveId(Integer id, String fieldName) {
        if (id == null || id <= 0) {
            throw new IllegalArgumentException(fieldName + " must be > 0");
        }
    }

    private void validatePositiveAmount(Integer amount) {
        if (amount == null || amount <= 0) {
            throw new IllegalArgumentException("amount must be > 0");
        }
    }
}
