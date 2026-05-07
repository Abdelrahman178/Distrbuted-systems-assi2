package com.marketplace.user.ejb;

import com.marketplace.user.entity.User;
import org.mindrot.jbcrypt.BCrypt;

import javax.ejb.Stateless;
import javax.persistence.EntityManager;
import javax.persistence.PersistenceContext;
import javax.persistence.TypedQuery;
import java.util.List;

/**
 * Stateless EJB — handles all user CRUD, login, and wallet operations.
 * A new instance (or pooled instance) is used per request; no conversational state.
 */
@Stateless
public class UserServiceBean {

    @PersistenceContext(unitName = "userPU")
    private EntityManager em;

    public User registerCustomer(String username, String password, double initialBalance) {
        if (findByUsername(username) != null) {
            throw new IllegalArgumentException("Username already exists: " + username);
        }
        User user = new User();
        user.setUsername(username);
        user.setPassword(BCrypt.hashpw(password, BCrypt.gensalt()));
        user.setRole("CUSTOMER");
        user.setWalletBalance(initialBalance);
        em.persist(user);
        return user;
    }

    public User registerProvider(String username, String password, String professionType) {
        if (findByUsername(username) != null) {
            throw new IllegalArgumentException("Username already exists: " + username);
        }
        User user = new User();
        user.setUsername(username);
        user.setPassword(BCrypt.hashpw(password, BCrypt.gensalt()));
        user.setRole("PROVIDER");
        user.setProfessionType(professionType);
        user.setWalletBalance(0.0);
        em.persist(user);
        return user;
    }

    public User login(String username, String password) {
        User user = findByUsername(username);
        if (user == null || !BCrypt.checkpw(password, user.getPassword())) {
            throw new IllegalArgumentException("Invalid credentials");
        }
        return user;
    }

    public User findById(Long id) {
        return em.find(User.class, id);
    }

    public User findByUsername(String username) {
        TypedQuery<User> q = em.createQuery(
            "SELECT u FROM User u WHERE u.username = :username", User.class);
        q.setParameter("username", username);
        List<User> results = q.getResultList();
        return results.isEmpty() ? null : results.get(0);
    }

    public List<User> findAllUsers() {
        return em.createQuery("SELECT u FROM User u", User.class).getResultList();
    }

    public User addFunds(Long customerId, double amount) {
        User user = em.find(User.class, customerId);
        if (user == null) throw new IllegalArgumentException("User not found");
        if (!"CUSTOMER".equals(user.getRole())) throw new IllegalArgumentException("Only customers have wallets");
        user.setWalletBalance(user.getWalletBalance() + amount);
        return em.merge(user);
    }

    public User deductFunds(Long customerId, double amount) {
        User user = em.find(User.class, customerId);
        if (user == null) throw new IllegalArgumentException("User not found");
        if (user.getWalletBalance() < amount) throw new IllegalArgumentException("Insufficient balance");
        user.setWalletBalance(user.getWalletBalance() - amount);
        return em.merge(user);
    }

    public User refundFunds(Long customerId, double amount) {
        User user = em.find(User.class, customerId);
        if (user == null) throw new IllegalArgumentException("User not found");
        user.setWalletBalance(user.getWalletBalance() + amount);
        return em.merge(user);
    }
}
