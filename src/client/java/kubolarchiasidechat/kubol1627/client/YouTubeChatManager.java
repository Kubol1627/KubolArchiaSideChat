package kubolarchiasidechat.kubol1627.client;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;

import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.HashSet;
import java.util.Set;

public class YouTubeChatManager {
    private static final HttpClient HTTP = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(8))
            .build();

    private static volatile boolean running = false;
    private static volatile String status = "OFFLINE";
    private static Thread pollThread;

    public static boolean isRunning() {
        return running;
    }

    public static String getStatus() {
        return status;
    }

    public static void connect(String apiKey, String videoIdOrUrl) {
        disconnect();
        String key = apiKey == null ? "" : apiKey.trim();
        String vid = extractVideoId(videoIdOrUrl == null ? "" : videoIdOrUrl.trim());

        if (key.isEmpty() || vid.isEmpty()) {
            status = "BRAK KLUCZA LUB ID";
            pushCard("§c[YT] §fWpisz najpierw API Key i ID transmisji!", 0xFFFF0033);
            return;
        }

        ConfigManager.setYtCredentials(key, vid);
        running = true;
        status = "ŁĄCZENIE...";

        pollThread = new Thread(() -> runLoop(key, vid), "KubolArchia-YT-Chat");
        pollThread.setDaemon(true);
        pollThread.start();
    }

    public static void disconnect() {
        running = false;
        status = "OFFLINE";
        if (pollThread != null) {
            pollThread.interrupt();
            pollThread = null;
        }
    }

    private static String extractVideoId(String input) {
        if (input.contains("v=")) {
            String part = input.substring(input.indexOf("v=") + 2);
            int amp = part.indexOf('&');
            return amp > 0 ? part.substring(0, amp) : part;
        }
        if (input.contains("youtu.be/")) {
            String part = input.substring(input.indexOf("youtu.be/") + 9);
            int q = part.indexOf('?');
            return q > 0 ? part.substring(0, q) : part;
        }
        if (input.contains("/live/")) {
            String part = input.substring(input.indexOf("/live/") + 6);
            int q = part.indexOf('?');
            return q > 0 ? part.substring(0, q) : part;
        }
        return input;
    }

    private static void runLoop(String apiKey, String videoId) {
        try {
            String liveChatId = fetchLiveChatId(apiKey, videoId);
            if (liveChatId == null || liveChatId.isEmpty()) {
                status = "BŁĄD: BRAK LIVE CHAT";
                running = false;
                pushCard("§c[YT] §fNie znaleziono czatu live dla ID: §e" + videoId, 0xFFFF0033);
                return;
            }

            status = "POŁĄCZONO";
            pushCard("§c[YT] §aPołączono z czatem transmisji!", 0xFF06D6A0);

            String nextPageToken = null;
            Set<String> seenIds = new HashSet<>();
            boolean firstFetch = true;

            while (running) {
                String url = "https://www.googleapis.com/youtube/v3/liveChat/messages?liveChatId="
                        + URLEncoder.encode(liveChatId, StandardCharsets.UTF_8)
                        + "&part=snippet,authorDetails&key="
                        + URLEncoder.encode(apiKey, StandardCharsets.UTF_8);
                if (nextPageToken != null && !nextPageToken.isEmpty()) {
                    url += "&pageToken=" + URLEncoder.encode(nextPageToken, StandardCharsets.UTF_8);
                }

                HttpRequest req = HttpRequest.newBuilder(URI.create(url))
                        .timeout(Duration.ofSeconds(10))
                        .GET()
                        .build();
                HttpResponse<String> resp = HTTP.send(req, HttpResponse.BodyHandlers.ofString());

                if (resp.statusCode() != 200) {
                    status = "BŁĄD HTTP " + resp.statusCode();
                    Thread.sleep(5000);
                    continue;
                }

                JsonObject json = JsonParser.parseString(resp.body()).getAsJsonObject();
                if (json.has("nextPageToken")) {
                    nextPageToken = json.get("nextPageToken").getAsString();
                }

                long waitMs = 4500;
                if (json.has("pollingIntervalMillis")) {
                    waitMs = Math.max(3000, json.get("pollingIntervalMillis").getAsLong());
                }

                if (json.has("items") && json.get("items").isJsonArray()) {
                    JsonArray items = json.getAsJsonArray("items");
                    for (JsonElement el : items) {
                        JsonObject item = el.getAsJsonObject();
                        String id = item.has("id") ? item.get("id").getAsString() : "";
                        if (id.isEmpty() || !seenIds.add(id)) continue;

                        if (firstFetch) continue; // pomijamy stare wiadomości sprzed połączenia

                        String author = "Widz";
                        if (item.has("authorDetails")) {
                            JsonObject ad = item.getAsJsonObject("authorDetails");
                            if (ad.has("displayName")) author = ad.get("displayName").getAsString();
                        }
                        String msg = "";
                        if (item.has("snippet")) {
                            JsonObject sn = item.getAsJsonObject("snippet");
                            if (sn.has("displayMessage")) msg = sn.get("displayMessage").getAsString();
                        }
                        if (!msg.isEmpty()) {
                            pushCard("§c§l[YT] §e" + author + "§8: §f" + msg, 0xFFFF0033);
                        }
                    }
                }
                firstFetch = false;
                Thread.sleep(waitMs);
            }
        } catch (InterruptedException ignored) {
            status = "OFFLINE";
        } catch (Exception e) {
            status = "BŁĄD POŁĄCZENIA";
            running = false;
            pushCard("§c[YT] §fRozłączono (błąd sieci lub API).", 0xFFFF0033);
        }
    }

    private static String fetchLiveChatId(String apiKey, String videoId) throws Exception {
        String url = "https://www.googleapis.com/youtube/v3/videos?part=liveStreamingDetails&id="
                + URLEncoder.encode(videoId, StandardCharsets.UTF_8)
                + "&key=" + URLEncoder.encode(apiKey, StandardCharsets.UTF_8);

        HttpRequest req = HttpRequest.newBuilder(URI.create(url))
                .timeout(Duration.ofSeconds(10))
                .GET()
                .build();
        HttpResponse<String> resp = HTTP.send(req, HttpResponse.BodyHandlers.ofString());
        if (resp.statusCode() != 200) return null;

        JsonObject json = JsonParser.parseString(resp.body()).getAsJsonObject();
        if (!json.has("items")) return null;
        JsonArray items = json.getAsJsonArray("items");
        if (items.isEmpty()) return null;

        JsonObject first = items.get(0).getAsJsonObject();
        if (!first.has("liveStreamingDetails")) return null;
        JsonObject details = first.getAsJsonObject("liveStreamingDetails");
        return details.has("activeLiveChatId") ? details.get("activeLiveChatId").getAsString() : null;
    }

    private static void pushCard(String text, int color) {
        Minecraft.getInstance().execute(() ->
                SideChatHud.addCard(Component.literal(text), color, 9000L)
        );
    }
}
