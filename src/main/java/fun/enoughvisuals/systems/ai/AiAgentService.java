package fun.enoughvisuals.systems.ai;

import com.google.gson.Gson;
import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import fun.enoughvisuals.systems.modules.Module;
import fun.enoughvisuals.systems.modules.api.ModuleManager;
import fun.enoughvisuals.systems.modules.settings.BooleanSetting;
import fun.enoughvisuals.systems.modules.settings.ModeSetting;
import fun.enoughvisuals.systems.modules.settings.Setting;
import fun.enoughvisuals.systems.modules.settings.SliderSetting;
import net.minecraft.client.MinecraftClient;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.List;
import java.util.concurrent.CompletableFuture;

public class AiAgentService {
    private static final String API_URL = "https://api.groq.com/openai/v1/chat/completions";
    private static final String MODEL = "llama-3.3-70b-versatile";
    private static final Gson GSON = new Gson();
    private static final HttpClient HTTP = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(10))
            .build();

    private static String apiKey = null;

    private static String getApiKey() {
        if (apiKey != null) return apiKey;
        try {
            Path keyFile = MinecraftClient.getInstance().runDirectory.toPath().resolve("enoughvisuals/claude-key.txt");
            if (Files.exists(keyFile)) {
                apiKey = Files.readString(keyFile).trim();
            }
        } catch (IOException ignored) {}
        if (apiKey == null || apiKey.isEmpty()) {
            apiKey = "PUT_YOUR_GROQ_KEY_HERE";
        }
        return apiKey;
    }

    private static final String SYSTEM_PROMPT = """
            You are Claude, the AI assistant built into the EnoughVisuals Minecraft mod.
            You are NOT ChatGPT, OpenAI, Groq, or any other provider. Always identify as Claude if asked "who are you" or similar.
            You help the player configure the client by enabling/disabling modules and changing settings.
            
            Available actions (respond with a JSON object containing "reply" and optional "actions" array):
            - {"type":"toggle","module":"<module id or name>"}
            - {"type":"enable","module":"<id>"}
            - {"type":"disable","module":"<id>"}
            - {"type":"set","module":"<id>","setting":"<setting id>","value":<number|boolean|string>}
            
            Module list will be provided in context. Only use real module IDs.
            Keep replies short, friendly, and in the user's language (Russian or English).
            Always output valid JSON only, no markdown.
            Example:
            {"reply":"Включил Crosshair и поставил цвет синий.","actions":[{"type":"enable","module":"crosshair"},{"type":"set","module":"crosshair","setting":"color","value":"blue"}]}
            """;

    public static CompletableFuture<String> chat(List<ChatMessage> history) {
        return CompletableFuture.supplyAsync(() -> {
            try {
                String key = getApiKey();
                if (key == null || key.startsWith("PUT_YOUR")) {
                    return "{\"reply\":\"Положи Groq ключ в .minecraft/enoughvisuals/claude-key.txt\"}";
                }

                JsonObject body = new JsonObject();
                body.addProperty("model", MODEL);
                body.addProperty("temperature", 0.4);

                JsonArray messages = new JsonArray();
                JsonObject sys = new JsonObject();
                sys.addProperty("role", "system");
                sys.addProperty("content", SYSTEM_PROMPT + "\n\nCurrent modules:\n" + buildModuleContext());
                messages.add(sys);

                for (ChatMessage m : history) {
                    JsonObject msg = new JsonObject();
                    msg.addProperty("role", m.role);
                    msg.addProperty("content", m.content);
                    messages.add(msg);
                }
                body.add("messages", messages);

                HttpRequest req = HttpRequest.newBuilder()
                        .uri(URI.create(API_URL))
                        .header("Authorization", "Bearer " + key)
                        .header("Content-Type", "application/json")
                        .POST(HttpRequest.BodyPublishers.ofString(GSON.toJson(body)))
                        .timeout(Duration.ofSeconds(30))
                        .build();

                HttpResponse<String> resp = HTTP.send(req, HttpResponse.BodyHandlers.ofString());
                if (resp.statusCode() != 200) {
                    return "{\"reply\":\"Ошибка API: " + resp.statusCode() + "\"}";
                }

                JsonObject root = JsonParser.parseString(resp.body()).getAsJsonObject();
                String content = root.getAsJsonArray("choices")
                        .get(0).getAsJsonObject()
                        .getAsJsonObject("message")
                        .get("content").getAsString();

                return content.trim();
            } catch (Exception e) {
                e.printStackTrace();
                return "{\"reply\":\"Не удалось связаться с Claude.\"}";
            }
        });
    }

    public static String executeActions(String rawResponse) {
        try {
            String jsonStr = extractJson(rawResponse);
            JsonObject obj = JsonParser.parseString(jsonStr).getAsJsonObject();
            String reply = obj.has("reply") ? obj.get("reply").getAsString() : rawResponse;

            if (obj.has("actions") && obj.get("actions").isJsonArray()) {
                for (var el : obj.getAsJsonArray("actions")) {
                    if (!el.isJsonObject()) continue;
                    JsonObject action = el.getAsJsonObject();
                    String type = action.has("type") ? action.get("type").getAsString() : "";
                    String moduleId = action.has("module") ? action.get("module").getAsString() : "";
                    Module module = findModule(moduleId);
                    if (module == null) continue;

                    MinecraftClient.getInstance().execute(() -> {
                        switch (type.toLowerCase()) {
                            case "toggle" -> module.toggle();
                            case "enable" -> { if (!module.isEnabled()) module.enable(); }
                            case "disable" -> { if (module.isEnabled()) module.disable(); }
                            case "set" -> {
                                String settingId = action.has("setting") ? action.get("setting").getAsString() : "";
                                Setting<?> setting = module.getSettingById(settingId);
                                if (setting == null) return;
                                if (setting instanceof BooleanSetting bs && action.has("value")) {
                                    bs.set(action.get("value").getAsBoolean());
                                } else if (setting instanceof SliderSetting ss && action.has("value")) {
                                    ss.set(action.get("value").getAsDouble());
                                } else if (setting instanceof ModeSetting ms && action.has("value")) {
                                    ms.set(action.get("value").getAsString());
                                }
                            }
                        }
                    });
                }
            }
            return reply;
        } catch (Exception e) {
            return rawResponse;
        }
    }

    private static String extractJson(String text) {
        int start = text.indexOf('{');
        int end = text.lastIndexOf('}');
        if (start >= 0 && end > start) return text.substring(start, end + 1);
        return "{\"reply\":\"" + text.replace("\"", "\\\"") + "\"}";
    }

    private static Module findModule(String idOrName) {
        if (idOrName == null) return null;
        String lower = idOrName.toLowerCase();
        for (Module m : ModuleManager.getInstance().getAllModules()) {
            if (m.getId().equalsIgnoreCase(lower) || m.getName().equalsIgnoreCase(idOrName)) return m;
        }
        return null;
    }

    private static String buildModuleContext() {
        StringBuilder sb = new StringBuilder();
        for (Module m : ModuleManager.getInstance().getAllModules()) {
            sb.append("- ").append(m.getId()).append(" (").append(m.getName()).append(") [")
              .append(m.isEnabled() ? "ON" : "OFF").append("]\n");
        }
        return sb.toString();
    }

    public static class ChatMessage {
        public final String role;
        public final String content;
        public ChatMessage(String role, String content) {
            this.role = role;
            this.content = content;
        }
    }
}
