package org.k4security.api.victim0917;

import java.io.IOException;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.Map;
import java.util.logging.Level;
import java.util.logging.Logger;

import jakarta.servlet.http.HttpServletRequest;

/**
 * Utility class for sending server-side Pendo Track Events via HTTP POST.
 */
public class PendoTracker {

    private static final Logger logger = Logger.getLogger(PendoTracker.class.getName());
    private static final String PENDO_TRACK_URL = "https://data.pendo.io/data/track";
    private static final String PENDO_INTEGRATION_KEY = "10ef08d9-3da1-49b8-bf5e-d4cfb0e0f308";

    private PendoTracker() {
    }

    /**
     * Sends a Pendo Track Event with request context.
     *
     * @param eventName  the event name
     * @param visitorId  unique user identifier
     * @param accountId  unique account identifier
     * @param properties map of event properties
     * @param req        the HTTP request for context extraction
     */
    public static void track(String eventName, String visitorId, String accountId,
                             Map<String, String> properties, HttpServletRequest req) {
        try {
            String json = buildJson(eventName, visitorId, accountId, properties, req);
            sendToApi(json);
        } catch (Exception e) {
            logger.log(Level.WARNING, "Failed to send Pendo track event: " + eventName, e);
        }
    }

    private static String buildJson(String eventName, String visitorId, String accountId,
                                    Map<String, String> properties, HttpServletRequest req) {
        StringBuilder sb = new StringBuilder();
        sb.append("{");
        sb.append("\"type\":\"track\",");
        sb.append("\"event\":\"").append(escapeJson(eventName)).append("\",");
        sb.append("\"visitorId\":\"").append(escapeJson(visitorId)).append("\",");
        sb.append("\"accountId\":\"").append(escapeJson(accountId)).append("\",");
        sb.append("\"timestamp\":").append(System.currentTimeMillis()).append(",");

        // Properties
        sb.append("\"properties\":{");
        if (properties != null && !properties.isEmpty()) {
            boolean first = true;
            for (Map.Entry<String, String> entry : properties.entrySet()) {
                if (!first) sb.append(",");
                sb.append("\"").append(escapeJson(entry.getKey())).append("\":\"")
                  .append(escapeJson(entry.getValue())).append("\"");
                first = false;
            }
        }
        sb.append("},");

        // Context from request
        sb.append("\"context\":{");
        if (req != null) {
            sb.append("\"ip\":\"").append(escapeJson(req.getRemoteAddr())).append("\",");
            String userAgent = req.getHeader("User-Agent");
            sb.append("\"userAgent\":\"").append(escapeJson(userAgent != null ? userAgent : "")).append("\",");
            sb.append("\"url\":\"").append(escapeJson(req.getRequestURI())).append("\"");
        }
        sb.append("}");

        sb.append("}");
        return sb.toString();
    }

    private static void sendToApi(String json) throws IOException {
        URL url = new URL(PENDO_TRACK_URL);
        HttpURLConnection conn = (HttpURLConnection) url.openConnection();
        try {
            conn.setRequestMethod("POST");
            conn.setRequestProperty("Content-Type", "application/json");
            conn.setRequestProperty("x-pendo-integration-key", PENDO_INTEGRATION_KEY);
            conn.setDoOutput(true);
            conn.setConnectTimeout(5000);
            conn.setReadTimeout(5000);

            byte[] body = json.getBytes(StandardCharsets.UTF_8);
            try (OutputStream os = conn.getOutputStream()) {
                os.write(body);
            }

            int responseCode = conn.getResponseCode();
            if (responseCode >= 400) {
                logger.log(Level.WARNING, "Pendo track API returned HTTP " + responseCode);
            }
        } finally {
            conn.disconnect();
        }
    }

    private static String escapeJson(String value) {
        if (value == null) return "";
        return value.replace("\\", "\\\\")
                     .replace("\"", "\\\"")
                     .replace("\n", "\\n")
                     .replace("\r", "\\r")
                     .replace("\t", "\\t");
    }
}
