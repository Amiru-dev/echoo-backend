package util;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Minimal loader for a local .env file.
 *
 * Lookup order:
 * 1. The path given by the echoo.env.file system property or ECHOO_ENV_FILE env var.
 * 2. The directory of the compiled classes and its parent directories
 *    (build/web/WEB-INF/classes -> project root in this NetBeans project).
 * 3. The current working directory and its parent directories.
 * 4. A ".env" resource on the classpath.
 */
final class EnvLoader {

    private static final String ENV_FILE = ".env";

    private EnvLoader() {
    }

    static Map<String, String> load() {
        String explicit = System.getProperty("echoo.env.file");
        if (explicit == null || explicit.isEmpty()) {
            explicit = System.getenv("ECHOO_ENV_FILE");
        }
        if (explicit != null && !explicit.isEmpty()) {
            Path path = Paths.get(explicit);
            if (!Files.isRegularFile(path)) {
                throw new IllegalStateException("Env file not found: " + path.toAbsolutePath());
            }
            return read(path);
        }

        Path fromClasses = findInAncestors(codeSourceDirectory());
        if (fromClasses != null) {
            return read(fromClasses);
        }

        Path fromWorkingDir = findInAncestors(Paths.get(System.getProperty("user.dir", ".")).toAbsolutePath());
        if (fromWorkingDir != null) {
            return read(fromWorkingDir);
        }

        InputStream stream = EnvLoader.class.getResourceAsStream("/" + ENV_FILE);
        if (stream != null) {
            try {
                return parse(new BufferedReader(new InputStreamReader(stream, StandardCharsets.UTF_8)));
            } catch (IOException ex) {
                throw new IllegalStateException("Failed to read classpath " + ENV_FILE, ex);
            } finally {
                try {
                    stream.close();
                } catch (IOException ignored) {
                    // ignore
                }
            }
        }

        return new LinkedHashMap<String, String>();
    }

    private static Path codeSourceDirectory() {
        try {
            URL location = EnvLoader.class.getProtectionDomain().getCodeSource().getLocation();
            if (location == null) {
                return null;
            }
            Path path = Paths.get(location.toURI());
            return Files.isDirectory(path) ? path : path.getParent();
        } catch (Exception ex) {
            return null;
        }
    }

    private static Path findInAncestors(Path start) {
        if (start == null) {
            return null;
        }
        for (Path dir = start.toAbsolutePath(); dir != null; dir = dir.getParent()) {
            Path candidate = dir.resolve(ENV_FILE);
            if (Files.isRegularFile(candidate)) {
                return candidate;
            }
        }
        return null;
    }

    private static Map<String, String> read(Path path) {
        try (BufferedReader reader = Files.newBufferedReader(path, StandardCharsets.UTF_8)) {
            return parse(reader);
        } catch (IOException ex) {
            throw new IllegalStateException("Failed to read env file " + path.toAbsolutePath(), ex);
        }
    }

    private static Map<String, String> parse(BufferedReader reader) throws IOException {
        Map<String, String> values = new LinkedHashMap<String, String>();
        String line;
        boolean first = true;
        while ((line = reader.readLine()) != null) {
            if (first && line.length() > 0 && line.charAt(0) == (char) 0xFEFF) {
                line = line.substring(1);
            }
            first = false;
            line = line.trim();
            if (line.isEmpty() || line.startsWith("#")) {
                continue;
            }
            if (line.startsWith("export ")) {
                line = line.substring("export ".length()).trim();
            }
            int equals = line.indexOf('=');
            if (equals <= 0) {
                continue;
            }
            String key = line.substring(0, equals).trim();
            String value = line.substring(equals + 1).trim();
            if (value.length() >= 2) {
                char firstChar = value.charAt(0);
                char lastChar = value.charAt(value.length() - 1);
                if ((firstChar == '"' && lastChar == '"') || (firstChar == '\'' && lastChar == '\'')) {
                    value = value.substring(1, value.length() - 1);
                }
            }
            values.put(key, value);
        }
        return values;
    }
}
