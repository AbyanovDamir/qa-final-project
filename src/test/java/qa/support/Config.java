package qa.support;

import java.io.IOException;
import java.io.InputStream;
import java.time.Duration;
import java.util.Properties;

public final class Config {
    private static final Properties VALUES = new Properties();
    static {
        try (InputStream stream = Config.class.getResourceAsStream("/config.properties")) {
            if (stream == null) throw new IllegalStateException("Missing config.properties");
            VALUES.load(stream);
        } catch (IOException e) { throw new ExceptionInInitializerError(e); }
    }
    private Config() { }
    public static String get(String key) { return System.getProperty(key, VALUES.getProperty(key, "")); }
    public static Duration timeout(String key) { return Duration.ofSeconds(Long.parseLong(get(key))); }
}
