package com.pika.aiwatcher;

import android.content.Context;
import android.content.SharedPreferences;
import org.json.JSONObject;
import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public final class ApiClient {
    public interface Callback { void done(boolean ok, String message); }
    private final SharedPreferences prefs;
    private final ExecutorService executor = Executors.newSingleThreadExecutor();

    public ApiClient(Context context) {
        prefs = context.getSharedPreferences("pika_watcher", Context.MODE_PRIVATE);
    }

    public boolean isConfigured() {
        return !prefs.getString("backend_url", "").trim().isEmpty()
                && !prefs.getString("api_key", "").trim().isEmpty();
    }

    public void addAccount(String accountUrl, Callback callback) {
        request("POST", "/api/v1/accounts", new JSONObjectBuilder().put("url", accountUrl).build(), callback);
    }

    private void request(String method, String path, String body, Callback callback) {
        executor.execute(() -> {
            HttpURLConnection connection = null;
            try {
                String base = prefs.getString("backend_url", "").trim().replaceAll("/+$", "");
                if (base.isEmpty()) { callback.done(false, "Backend chưa cấu hình"); return; }
                URL endpoint = new URL(base + path);
                connection = (HttpURLConnection) endpoint.openConnection();
                connection.setRequestMethod(method);
                connection.setConnectTimeout(10000);
                connection.setReadTimeout(20000);
                connection.setRequestProperty("Accept", "application/json");
                connection.setRequestProperty("X-API-Key", prefs.getString("api_key", ""));
                if (body != null) {
                    connection.setDoOutput(true);
                    connection.setRequestProperty("Content-Type", "application/json");
                    try (OutputStream out = connection.getOutputStream()) { out.write(body.getBytes(StandardCharsets.UTF_8)); }
                }
                int code = connection.getResponseCode();
                InputStream stream = code >= 400 ? connection.getErrorStream() : connection.getInputStream();
                String response = read(stream);
                callback.done(code >= 200 && code < 300, response.isEmpty() ? ("HTTP " + code) : response);
            } catch (Exception e) {
                callback.done(false, e.getClass().getSimpleName() + ": " + e.getMessage());
            } finally {
                if (connection != null) connection.disconnect();
            }
        });
    }

    private static String read(InputStream stream) throws Exception {
        if (stream == null) return "";
        StringBuilder result = new StringBuilder();
        try (BufferedReader reader = new BufferedReader(new InputStreamReader(stream, StandardCharsets.UTF_8))) {
            String line; while ((line = reader.readLine()) != null) result.append(line);
        }
        return result.toString();
    }

    private static final class JSONObjectBuilder {
        private final JSONObject object = new JSONObject();
        JSONObjectBuilder put(String key, String value) {
            try {
                object.put(key, value);
                return this;
            } catch (Exception e) {
                throw new IllegalArgumentException("Cannot create JSON request", e);
            }
        }
        String build() { return object.toString(); }
    }
}
