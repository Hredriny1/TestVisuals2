package fun.enoughvisuals.systems.debug;

import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public final class ModLog {
    public enum Level { INFO, WARN, ERROR }

    public record Entry(String time, Level level, String message) {}

    private static final DateTimeFormatter FMT = DateTimeFormatter.ofPattern("HH:mm:ss");
    private static final List<Entry> ENTRIES = Collections.synchronizedList(new ArrayList<>());
    private static final int MAX = 200;

    private ModLog() {}

    public static void info(String msg) { add(Level.INFO, msg); }
    public static void warn(String msg) { add(Level.WARN, msg); }
    public static void error(String msg) { add(Level.ERROR, msg); }

    private static void add(Level level, String msg) {
        if (msg == null || msg.isBlank()) return;
        String time = LocalTime.now().format(FMT);
        ENTRIES.add(new Entry(time, level, msg.trim()));
        while (ENTRIES.size() > MAX) ENTRIES.remove(0);
    }

    public static List<Entry> snapshot() {
        synchronized (ENTRIES) {
            return new ArrayList<>(ENTRIES);
        }
    }

    public static void clear() {
        ENTRIES.clear();
    }
}
