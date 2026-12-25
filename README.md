# Echoo

## Configuration

Database credentials are **not** stored in this repository.

Copy `.env.example` to `.env` in the project root (next to `build.xml`) and fill
in your local database credentials:

```
DB_URL=jdbc:mysql://localhost:3306/echoo?useSSL=false&allowPublicKeyRetrieval=true
DB_USERNAME=root
DB_PASSWORD=your-mysql-password
```

`.env` is listed in `.gitignore` and must never be committed.

At startup, `src/java/util/EnvLoader.java` looks for `.env` in the project root
(via the working directory / compiled classes ancestors), and
`src/java/util/HibernateUtil.java` injects `DB_URL`, `DB_USERNAME` and
`DB_PASSWORD` into the Hibernate configuration. `DB_URL` and `DB_USERNAME` are
optional; values from `hibernate.cfg.xml` are used when they are omitted.
