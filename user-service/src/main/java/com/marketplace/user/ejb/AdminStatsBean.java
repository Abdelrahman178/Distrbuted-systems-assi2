package com.marketplace.user.ejb;

import com.marketplace.user.entity.User;
import org.mindrot.jbcrypt.BCrypt;

import javax.annotation.PostConstruct;
import javax.ejb.Singleton;
import javax.ejb.Startup;
import javax.persistence.EntityManager;
import javax.persistence.PersistenceContext;
import java.util.List;
import java.util.logging.Logger;

/**
 * Singleton EJB — exactly one instance exists in the container.
 * @Startup ensures it runs at deployment time to seed the default admin.
 */
@Singleton
@Startup
public class AdminStatsBean {

    private static final Logger LOG = Logger.getLogger(AdminStatsBean.class.getName());

    @PersistenceContext(unitName = "userPU")
    private EntityManager em;

    @PostConstruct
    public void init() {
        LOG.info("AdminStatsBean (Singleton) initialized — seeding default admin if needed...");
        List<User> admins = em.createQuery(
            "SELECT u FROM User u WHERE u.role = 'ADMIN'", User.class).getResultList();
        if (admins.isEmpty()) {
            User admin = new User();
            admin.setUsername("admin");
            admin.setPassword(BCrypt.hashpw("admin123", BCrypt.gensalt()));
            admin.setRole("ADMIN");
            admin.setWalletBalance(0.0);
            em.persist(admin);
            LOG.info("Default admin created — username: admin, password: admin123");
        }
    }

    public long getTotalUserCount() {
        return (long) em.createQuery("SELECT COUNT(u) FROM User u").getSingleResult();
    }

    public long getCustomerCount() {
        return (long) em.createQuery(
            "SELECT COUNT(u) FROM User u WHERE u.role = 'CUSTOMER'").getSingleResult();
    }

    public long getProviderCount() {
        return (long) em.createQuery(
            "SELECT COUNT(u) FROM User u WHERE u.role = 'PROVIDER'").getSingleResult();
    }
}
