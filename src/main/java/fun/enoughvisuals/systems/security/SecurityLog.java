package fun.enoughvisuals.systems.security;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

/** Writes security events to logs/enoughvisuals-security.log with rotation. */
public final class SecurityLog {
    private static final Path LOG = Path.of("logs", "enoughvisuals-security.log");
    private static final DateTimeFormatter FMT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");
    private static final long MAX_SIZE = 5 * 1024 * 1024;

    private SecurityLog() {}

    public static void write(String event) {
        try {
            Files.createDirectories(LOG.getParent());
            if (Files.exists(LOG) && Files.size(LOG) > MAX_SIZE) {
                Path old = LOG.resolveSibling("enoughvisuals-security.log.old");
                Files.move(LOG, old, java.nio.file.StandardCopyOption.REPLACE_EXISTING);
            }
            String line = LocalDateTime.now().format(FMT) + " " + event + "\n";
            Files.writeString(LOG, line, StandardOpenOption.CREATE, StandardOpenOption.APPEND);
        } catch (IOException ignored) {}
    }
}
