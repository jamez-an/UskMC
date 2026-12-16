package com.usk.eventos;

import java.io.InputStream;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

public class MineSkinService {

    private final Map<String, SkinTexture> cache = new ConcurrentHashMap<>();

    public record SkinTexture(String value, String signature) {}

    public SkinTexture getTexture(String pngUrl) {
        SkinTexture cached = cache.get(pngUrl);
        if (cached != null) return cached;

        HttpURLConnection conn = null;
        try {
            URI uri = URI.create("https://api.mineskin.org/generate/url");
            conn = (HttpURLConnection) uri.toURL().openConnection();
            conn.setRequestMethod("POST");
            conn.setRequestProperty("Content-Type", "application/json");
            conn.setRequestProperty("User-Agent", "UskEventos/1.0");
            conn.setDoOutput(true);
            conn.setConnectTimeout(10000);
            conn.setReadTimeout(10000);

            String body = "{\"url\":\"" + pngUrl + "\"}";
            try (OutputStream os = conn.getOutputStream()) {
                os.write(body.getBytes(StandardCharsets.UTF_8));
            }

            if (conn.getResponseCode() != 200) return null;

            String json;
            try (InputStream is = conn.getInputStream()) {
                json = new String(is.readAllBytes(), StandardCharsets.UTF_8);
            }

            String value = extract(json, "\"value\":\"");
            String signature = extract(json, "\"signature\":\"");
            if (value == null) return null;

            SkinTexture result = new SkinTexture(value, signature);
            cache.put(pngUrl, result);
            return result;
        } catch (Exception e) {
            return null;
        } finally {
            if (conn != null) conn.disconnect();
        }
    }

    private String extract(String json, String key) {
        int start = json.indexOf(key);
        if (start == -1) return null;
        start += key.length();
        int end = json.indexOf("\"", start);
        return end == -1 ? null : json.substring(start, end);
    }
}
