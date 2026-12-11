package fun.enoughvisuals.systems.network;

import fun.enoughvisuals.systems.modules.Module;
import fun.enoughvisuals.systems.modules.api.ModuleManager;
import net.minecraft.client.MinecraftClient;
import net.minecraft.text.Text;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.Timestamp;
import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.Properties;
import java.util.concurrent.CompletableFuture;

/** Checks bans against TiDB Cloud. Forces modules off and notifies in chat. */
public final class BanService {
    private static final Logger LOGGER = LoggerFactory.getLogger("EnoughVisuals/Bans");
    private static final String HOST = "gateway01.ap-northeast-1.prod.aws.tidbcloud.com";
    private static final int PORT = 4000;
    private static final String USER = "UkV4n1c16pzCUMm.root";
    private static final String PASS = "5nM716kqtRwepIft";
    private static final String DB = "customvisuals";
    private static final ZoneId MSK = ZoneId.of("Europe/Moscow");
    private static final DateTimeFormatter FMT = DateTimeFormatter.ofPattern("dd.MM.yyyy HH:mm");

    private static volatile BanInfo cached;
    private static volatile boolean checking;
    private static volatile boolean notified;

    private BanService() {}

    public static void checkAsync() {
        if (checking) return;
        MinecraftClient client = MinecraftClient.getInstance();
        if (client == null || client.getSession() == null) return;
        String nick = client.getSession().getUsername();
        if (nick == null || nick.isBlank()) return;
        checking = true;
        CompletableFuture.runAsync(() -> {
            try {
                Class.forName("com.mysql.cj.jdbc.Driver");
                cached = query(nick);
                if (cached != null && cached.active()) {
                    LOGGER.info("BANNED {} until {}", nick, cached.untilMsk());
                    forceDisableAll();
                    notifyChat();
                } else {
                    LOGGER.info("Clean: {}", nick);
                    cached = null;
                }
            } catch (Throwable e) {
                LOGGER.warn("Ban check failed: {}", e.getMessage());
                cached = null;
            } finally {
                checking = false;
            }
        });
    }

    public static BanInfo current() { return cached; }
    public static boolean isBanned() { return cached != null && cached.active(); }

    private static void forceDisableAll() {
        try {
            for (Module m : ModuleManager.getInstance().getModules()) {
                if (m.isEnabled()) m.disable();
            }
        } catch (Exception ignored) {}
    }

    private static void notifyChat() {
        if (notified || cached == null) return;
        notified = true;
        MinecraftClient client = MinecraftClient.getInstance();
        if (client == null || client.player == null) return;
        client.execute(() -> {
            if (client.player != null && cached != null) {
                client.player.sendMessage(Text.literal("§cВам заблокировали доступ до §f" + cached.untilMsk() + " МСК"), false);
            }
        });
    }

    public static boolean addBan(String nick, String reason, long hours) {
        if (nick == null || nick.isBlank() || hours <= 0) return false;
        Instant expires = Instant.now().plusSeconds(hours * 3600L);
        try {
            Class.forName("com.mysql.cj.jdbc.Driver");
            try (Connection c = connect();
                 PreparedStatement ps = c.prepareStatement(
                         "INSERT INTO bans (nickname, reason, expires_at, banned_by, active) VALUES (?,?,?,?,1)")) {
                ps.setString(1, nick.trim());
                ps.setString(2, reason == null || reason.isBlank() ? "Нарушение" : reason.trim());
                ps.setTimestamp(3, Timestamp.from(expires));
                ps.setString(4, "pengvin453");
                ps.executeUpdate();
                return true;
            }
        } catch (Exception e) {
            LOGGER.warn("Failed to add ban", e);
            return false;
        }
    }

    private static BanInfo query(String nick) throws Exception {
        try (Connection c = connect();
             PreparedStatement ps = c.prepareStatement(
                     "SELECT reason, expires_at FROM bans WHERE nickname = ? AND active = 1 AND expires_at > NOW() ORDER BY expires_at DESC LIMIT 1")) {
            ps.setString(1, nick);
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) return null;
                Instant exp = rs.getTimestamp("expires_at").toInstant();
                String reason = rs.getString("reason");
                String until = FMT.format(exp.atZone(MSK));
                return new BanInfo(nick, reason, until, true);
            }
        }
    }

    private static Connection connect() throws Exception {
        String url = "jdbc:mysql://" + HOST + ":" + PORT + "/" + DB
                + "?sslMode=REQUIRED&enabledTLSProtocols=TLSv1.2,TLSv1.3&connectTimeout=6000&socketTimeout=8000";
        Properties props = new Properties();
        props.setProperty("user", USER);
        props.setProperty("password", PASS);
        props.setProperty("useUnicode", "true");
        props.setProperty("characterEncoding", "utf8");
        return DriverManager.getConnection(url, props);
    }

    public record BanInfo(String nick, String reason, String untilMsk, boolean active) {}
}
