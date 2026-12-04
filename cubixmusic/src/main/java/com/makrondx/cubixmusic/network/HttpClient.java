package com.makrondx.cubixmusic.network;

import com.makrondx.cubixmusic.CubixMusic;
import com.makrondx.cubixmusic.config.CubixConfig;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URI;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.stream.Collectors;

public class HttpClient {

    public static String get(String urlString) throws Exception {
        return get(urlString, null);
    }

    public static String get(String urlString, String userAgent) throws Exception {
        URL url = URI.create(urlString).toURL();
        HttpURLConnection conn = (HttpURLConnection) url.openConnection();
        conn.setRequestMethod("GET");
        conn.setConnectTimeout(CubixConfig.INSTANCE.networkTimeoutMs);
        conn.setReadTimeout(CubixConfig.INSTANCE.networkTimeoutMs);
        conn.setRequestProperty("User-Agent", userAgent != null ? userAgent : "CubixMusic/1.0.0 (Minecraft Fabric Mod)");
        conn.setRequestProperty("Accept", "application/json");

        int code = conn.getResponseCode();
        if (code >= 200 && code < 300) {
            try (BufferedReader reader = new BufferedReader(
                    new InputStreamReader(conn.getInputStream(), StandardCharsets.UTF_8))) {
                return reader.lines().collect(Collectors.joining("\n"));
            }
        } else {
            String error = "";
            try (BufferedReader reader = new BufferedReader(
                    new InputStreamReader(conn.getErrorStream(), StandardCharsets.UTF_8))) {
                error = reader.lines().collect(Collectors.joining("\n"));
            } catch (Exception ignored) {}
            throw new RuntimeException("HTTP " + code + " for " + urlString + " → " + error);
        }
    }

    public static byte[] downloadBytes(String urlString) throws Exception {
        URL url = URI.create(urlString).toURL();
        HttpURLConnection conn = (HttpURLConnection) url.openConnection();
        conn.setRequestMethod("GET");
        conn.setConnectTimeout(CubixConfig.INSTANCE.networkTimeoutMs);
        conn.setReadTimeout(60000);
        conn.setRequestProperty("User-Agent", "CubixMusic/1.0.0");

        int code = conn.getResponseCode();
        if (code >= 200 && code < 300) {
            return conn.getInputStream().readAllBytes();
        }
        throw new RuntimeException("Download failed HTTP " + code);
    }
}
