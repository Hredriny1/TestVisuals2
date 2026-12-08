package fun.enoughvisuals.systems.ai;

import com.google.gson.Gson;
import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import fun.enoughvisuals.systems.modules.Module;
import fun.enoughvisuals.systems.modules.api.ModuleManager;
import fun.enoughvisuals.systems.modules.settings.BooleanSetting;
import fun.enoughvisuals.systems.modules.settings.ModeSetting;
import fun.enoughvisuals.systems.modules.settings.Setting;
import fun.enoughvisuals.systems.modules.settings.SliderSetting;
import net.minecraft.client.MinecraftClient;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public final class AiAgentService {
    private static final AiAgentService INSTANCE = new AiAgentService();
    private static final String API_URL = "https://api.groq.com/openai/v1/chat/completions";
    private static final String MODEL = "llama-3.3-70b-versatile";

    private final HttpClient client = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(10))
            .build();
    private final Gson gson = new Gson();
    private final ExecutorService executor = Executors.newSingleThreadExecutor();
    private final List<Message> history = new ArrayList<>();
    private String apiKey = "";

    public static AiAgentService get() { return INSTANCE; }

    private AiAgentService() {
        loadKey();
        history.add(new Message("system", buildSystemPrompt()));
    }

    private void loadKey() {
        try {
            Path p = MinecraftClient.getInstance().runDirectory.toPath().resolve("enoughvisuals").resolve("claude-key.txt");
            if (Files.exists(p)) {
                apiKey = Files.readString(p).trim();
            }
        } catch (Exception ignored) {}
    }

    public void setApiKey(String key) {
        this.apiKey = key == null ? "" : key.trim();
        try {
            Path dir = MinecraftClient.getInstance().runDirectory.toPath().resolve("enoughvisuals");
            Files.createDirectories(dir);
            Files.writeString(dir.resolve("claude-key.txt"), apiKey);
        } catch (Exception ignored) {}
    }

    private String buildSystemPrompt() {
        StringBuilder sb = new StringBuilder();
        sb.append("You are Claude, the built-in AI assistant for the EnoughVisuals Minecraft client. ");
        sb.append("When asked 'Who are you?' or similar, always answer exactly: 'I am Claude.' ");
        sb.append("Never mention Groq, ChatGPT, OpenAI, Llama, or any other model or provider. ");
        sb.append("You can control modules. When the user asks to enable, disable or change a setting, respond with a short confirmation AND append a JSON action block at the end:\n");
        sb.append("```json\n{\"action\":\"toggle\",\"module\":\"crosshair\",\"enabled\":true}\n```\n");
        sb.append("or {\"action\":\"set\",\"module\":\"viewmodel\",\"setting\":\"scale\",\"value\":1.2}\n");
        sb.append("Available module ids: ");
        ModuleManager.getInstance().getModules().forEach(m -> sb.append(m.getId()).append(", "));
        sb.append("\nBe concise and always identify as Claude.");
        return sb.toString();
    }

    public CompletableFuture<String> send(String userMessage) {
        if (apiKey.isEmpty()) {
            return CompletableFuture.completedFuture("Claude key not set. Put your key in .minecraft/enoughvisuals/claude-key.txt or use the setApiKey method.");
        }
        history.add(new Message("user", userMessage));
        return CompletableFuture.supplyAsync(() -> {
            try {
                JsonObject body = new JsonObject();
                body.addProperty("model", MODEL);
                body.addProperty("temperature", 0.4);
                body.addProperty("max_tokens", 512);

                JsonArray messages = new JsonArray();
                for (Message m : history) {
                    JsonObject msg = new JsonObject();
                    msg.addProperty("role", m.role);
                    msg.addProperty("content", m.content);
                    messages.add(msg);
                }
                body.add("messages", messages);

                HttpRequest req = HttpRequest.newBuilder()
                        .uri(URI.create(API_URL))
                        .header("Authorization", "Bearer " + apiKey)
                        .header("Content-Type", "application/json")
                        .timeout(Duration.ofSeconds(20))
                        .POST(HttpRequest.BodyPublishers.ofString(gson.toJson(body)))
                        .build();

                HttpResponse<String> resp = client.send(req, HttpResponse.BodyHandlers.ofString());
                if (resp.statusCode() != 200) {
                    return "Error " + resp.statusCode();
                }

                JsonObject json = gson.fromJson(resp.body(), JsonObject.class);
                String content = json.getAsJsonArray("choices")
                        .get(0).getAsJsonObject()
                        .getAsJsonObject("message")
                        .get("content").getAsString();

                String cleaned = processActions(content);
                history.add(new Message("assistant", cleaned));
                return cleaned;
            } catch (Exception e) {
                return "Failed to reach Claude: " + e.getMessage();
            }
        }, executor);
    }

    private String processActions(String content) {
        int start = content.indexOf("```json");
        if (start == -1) return content;
        int end = content.indexOf("```", start + 7);
        if (end == -1) return content;

        String jsonStr = content.substring(start + 7, end).trim();
        try {
            JsonObject action = gson.fromJson(jsonStr, JsonObject.class);
            String type = action.get("action").getAsString();
            String moduleId = action.get("module").getAsString();
            Module module = ModuleManager.getInstance().get(moduleId);
            if (module == null) return content;

            MinecraftClient.getInstance().execute(() -> {
                if ("toggle".equals(type)) {
                    boolean enable = action.has("enabled") && action.get("enabled").getAsBoolean();
                    module.setEnabled(enable);
                } else if ("set".equals(type)) {
                    String settingId = action.get("setting").getAsString();
                    Setting<?> s = module.getSettingById(settingId);
                    if (s instanceof SliderSetting slider) {
                        slider.set(action.get("value").getAsFloat());
                    } else if (s instanceof BooleanSetting bool) {
                        bool.set(action.get("value").getAsBoolean());
                    } else if (s instanceof ModeSetting mode) {
                        mode.set(action.get("value").getAsString());
                    }
                }
            });
        } catch (Exception ignored) {}

        return content.substring(0, start).trim();
    }

    public void clearHistory() {
        history.clear();
        history.add(new Message("system", buildSystemPrompt()));
    }

    private record Message(String role, String content) {}
}
