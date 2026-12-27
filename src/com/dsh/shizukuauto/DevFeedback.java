package com.dsh.shizukuauto;

import android.content.Context;
import android.os.Build;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.ArrayList;
import java.util.List;

/** 开发者专用：本机判定 + 拉取仓库里的适配反馈 Issue。 */
final class DevFeedback {
    // 仅开发者本人手机（HUAWEI FIN-AL60a，系统构建指纹）
    private static final String DEV_FINGERPRINT =
            "HUAWEI/FOA-AL60A/HWFOA-Q:12/HUAWEIFIN-AL60a/104.2.0.213C00:user/release-keys";

    static final class Item {
        String title = "", body = "", url = "", state = "", created = "";
    }

    private DevFeedback() {}

    static boolean isDeveloper(Context ctx) {
        return DEV_FINGERPRINT.equals(Build.FINGERPRINT);
    }

    static List<Item> fetch() throws Exception {
        HttpURLConnection c = (HttpURLConnection) new URL(
                "https://api.github.com/repos/li20100601/ShizukuAuto/issues"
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

    private static String read(InputStream in) throws Exception {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        byte[] buf = new byte[8192];
        int n;
        while ((n = in.read(buf)) >= 0) out.write(buf, 0, n);
        return new String(out.toByteArray(), "UTF-8");
    }
}
