# Echoo

## Configuration

The database password is **not** stored in this repository.

Before running the project, set the `DB_PASSWORD` environment variable for the
process that runs the app server (e.g. NetBeans / GlassFish):

```
DB_PASSWORD=your-mysql-password
```

To connect to a non-local database or a different user, also override
`hibernate.connection.url` / `hibernate.connection.username` in
`src/java/hibernate.cfg.xml`. `src/java/util/HibernateUtil.java` injects the
password at runtime from `DB_PASSWORD` (or the `-Ddb.password` JVM system
property).
