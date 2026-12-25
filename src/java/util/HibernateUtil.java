package util;

import org.hibernate.SessionFactory;
import org.hibernate.cfg.Configuration;

public class HibernateUtil {

    private static final SessionFactory sessionFactory;

    static {
        try {
            String dbPassword = System.getenv("DB_PASSWORD");
            if (dbPassword == null || dbPassword.isEmpty()) {
                dbPassword = System.getProperty("db.password");
            }
            if (dbPassword == null || dbPassword.isEmpty()) {
                throw new IllegalStateException(
                        "Database password is not configured. Set the DB_PASSWORD environment variable (or -Ddb.password).");
            }

            Configuration configure = new Configuration();
            configure.configure("hibernate.cfg.xml");
            configure.setProperty("hibernate.connection.password", dbPassword);
            sessionFactory = configure.buildSessionFactory();
        } catch (Throwable ex) {
            System.err.println("Initial SessionFactory creation failed." + ex);
            throw new ExceptionInInitializerError(ex);
        }
    }

    public static SessionFactory getSessionFactory() {
        return sessionFactory;
    }

    public static void shutdown() {
        getSessionFactory().close();
    }
}
