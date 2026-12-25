package util;

import java.util.Map;
import org.hibernate.SessionFactory;
import org.hibernate.cfg.Configuration;

public class HibernateUtil {

    private static final SessionFactory sessionFactory;

    static {
        try {
            Map<String, String> env = EnvLoader.load();

            String dbUrl = firstNonEmpty(env.get("DB_URL"), System.getenv("DB_URL"), System.getProperty("db.url"));
            String dbUsername = firstNonEmpty(env.get("DB_USERNAME"), System.getenv("DB_USERNAME"), System.getProperty("db.username"));
            String dbPassword = firstNonEmpty(env.get("DB_PASSWORD"), System.getenv("DB_PASSWORD"), System.getProperty("db.password"));

            if (dbPassword == null) {
                throw new IllegalStateException(
                        "Database password is not configured. Create a .env file in the project root with "
                        + "DB_PASSWORD=your-password (see .env.example).");
            }

            Configuration configure = new Configuration();
            configure.configure("hibernate.cfg.xml");
            if (dbUrl != null) {
                configure.setProperty("hibernate.connection.url", dbUrl);
            }
            if (dbUsername != null) {
                configure.setProperty("hibernate.connection.username", dbUsername);
            }
            configure.setProperty("hibernate.connection.password", dbPassword);
            sessionFactory = configure.buildSessionFactory();
        } catch (Throwable ex) {
            System.err.println("Initial SessionFactory creation failed." + ex);
            throw new ExceptionInInitializerError(ex);
        }
    }

    private static String firstNonEmpty(String... values) {
        for (String value : values) {
            if (value != null && !value.isEmpty()) {
                return value;
            }
        }
        return null;
    }

    public static SessionFactory getSessionFactory() {
        return sessionFactory;
    }

    public static void shutdown() {
        getSessionFactory().close();
    }
}
