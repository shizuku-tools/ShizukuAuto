package com.dsh.shizukuauto;

import android.content.Context;
import android.os.Build;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Date;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/** 开发者专用：本机判定 + 拉取适配反馈（应用内直发 + GitHub Issue）。 */
final class DevFeedback {
    // 仅开发者本人手机（HUAWEI FIN-AL60a，系统构建指纹）
    private static final String DEV_FINGERPRINT =
            "HUAWEI/FOA-AL60A/HWFOA-Q:12/HUAWEIFIN-AL60a/104.2.0.213C00:user/release-keys";
    // 无需登录的匿名反馈通道（ntfy.sh 公开 topic，不对外展示）
    private static final String NTFY_TOPIC = "shizukuauto-fb-a3f7c9d2e6b84f10";

    static final class Item {
        String id = "", title = "", body = "", url = "", state = "", created = "";
    }

    private DevFeedback() {}

    static boolean isDeveloper(Context ctx) {
        return DEV_FINGERPRINT.equals(Build.FINGERPRINT);
    }

    /** 应用内直接发送：POST 到 ntfy topic，无需用户登录。 */
    static void send(String text) throws Exception {
        HttpURLConnection c = (HttpURLConnection) new URL("https://ntfy.sh/" + NTFY_TOPIC)
                .openConnection();
        c.setConnectTimeout(10000);
        c.setReadTimeout(15000);
        c.setRequestMethod("POST");
        c.setDoOutput(true);
        c.setRequestProperty("User-Agent", "ShizukuAuto");
        c.setRequestProperty("Content-Type", "text/plain; charset=utf-8");
        byte[] data = text.getBytes(StandardCharsets.UTF_8);
        c.setFixedLengthStreamingMode(data.length);
        try (OutputStream out = c.getOutputStream()) {
            out.write(data);
        }
        int code = c.getResponseCode();
        c.disconnect();
        if (code != 200) throw new Exception("ntfy HTTP " + code);
    }

    static List<Item> fetch() throws Exception {
        List<Item> out = new ArrayList<>();
        String error = null;
        try {
            out.addAll(fetchNtfy());
        } catch (Exception e) {
            error = e.getMessage();
        }
        try {
            out.addAll(fetchGithub());
        } catch (Exception e) {
            if (error == null) error = e.getMessage();
        }
        if (out.isEmpty() && error != null) throw new Exception(error);
        return out;
    }

    private static List<Item> fetchNtfy() throws Exception {
        HttpURLConnection c = (HttpURLConnection) new URL(
                "https://ntfy.sh/" + NTFY_TOPIC + "/json?poll=1&since=all")
                .openConnection();
        c.setConnectTimeout(10000);
        c.setReadTimeout(15000);
        c.setRequestProperty("User-Agent", "ShizukuAuto");
        Map<String, Item> byId = new LinkedHashMap<>();
        try {
            int code = c.getResponseCode();
            if (code != 200) throw new Exception("ntfy HTTP " + code);
            SimpleDateFormat fmt = new SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.US);
            try (BufferedReader br = new BufferedReader(
                    new InputStreamReader(c.getInputStream(), StandardCharsets.UTF_8))) {
                String line;
                while ((line = br.readLine()) != null) {
                    JSONObject o;
                    try {
                        o = new JSONObject(line);
                    } catch (Exception ignored) {
                        continue;
                    }
                    String event = o.optString("event", "");
                    String id = o.optString("id", "");
                    if ("message_delete".equals(event)) {
                        String target = o.optString("sequence_id", id);
                        if (!target.isEmpty()) byId.remove(target);
                        continue;
                    }
                    if (!"message".equals(event)) continue;
                    String msg = o.optString("message", "");
                    if (msg.trim().isEmpty()) continue;
                    Item it = new Item();
                    it.id = "ntfy:" + (id.isEmpty()
                            ? Integer.toHexString((msg + o.optLong("time", 0)).hashCode()) : id);
                    it.body = msg;
                    it.title = titleFromInfo(msg);
                    long time = o.optLong("time", 0);
                    it.created = time > 0 ? fmt.format(new Date(time * 1000L)) : "";
                    it.state = "应用内";
                    it.url = "";
                    byId.put(id, it);
                }
            }
        } finally {
            c.disconnect();
        }
        List<Item> out = new ArrayList<>(byId.values());
        Collections.reverse(out);
        return out;
    }

    private static List<Item> fetchGithub() throws Exception {
        HttpURLConnection c = (HttpURLConnection) new URL(
                "https://api.github.com/repos/shizuku-tools/ShizukuAuto/issues"
                        + "?state=all&per_page=50&sort=created&direction=desc")
                .openConnection();
        c.setConnectTimeout(10000);
        c.setReadTimeout(15000);
        c.setRequestProperty("User-Agent", "ShizukuAuto");
        c.setRequestProperty("Accept", "application/vnd.github+json");
        try {
            int code = c.getResponseCode();
            if (code != 200) throw new Exception("GitHub HTTP " + code);
            String json;
            try (InputStream in = c.getInputStream()) {
                json = read(in);
            }
            JSONArray arr = new JSONArray(json);
            List<Item> out = new ArrayList<>();
            for (int i = 0; i < arr.length(); i++) {
                JSONObject o = arr.optJSONObject(i);
                if (o == null || o.has("pull_request")) continue;
                String title = o.optString("title", "");
                String body = o.optString("body", "");
                if (!title.startsWith("适配反馈") && !body.contains("【ShizukuAuto 适配反馈】")) {
                    continue;
                }
                Item it = new Item();
                String number = o.optString("number", "");
                if (number.isEmpty()) number = o.optString("id", "");
                it.id = "gh:" + number;
                it.title = title;
                it.body = body;
                it.url = o.optString("html_url", "");
                it.state = o.optString("state", "");
                it.created = o.optString("created_at", "");
                out.add(it);
            }
            return out;
        } finally {
            c.disconnect();
        }
    }

    private static String titleFromInfo(String body) {
        for (String line : body.split("\n")) {
            String t = line.trim();
            if (t.startsWith("机型:")) {
                String model = t.substring("机型:".length()).trim();
                if (!model.isEmpty()) return "适配反馈：" + model;
            }
        }
        return "适配反馈";
    }

    private static String read(InputStream in) throws Exception {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        byte[] buf = new byte[8192];
        int n;
        while ((n = in.read(buf)) >= 0) out.write(buf, 0, n);
        return new String(out.toByteArray(), StandardCharsets.UTF_8);
    }
}
