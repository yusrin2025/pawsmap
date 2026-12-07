package com.pawsmap.app;

import android.content.Context;
import android.os.Build;
import android.os.Handler;
import android.os.Looper;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.SocketTimeoutException;
import java.net.URL;
import java.net.URLEncoder;
import java.net.UnknownHostException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * Talks to the group's own PHP server over HTTP (JSON). Runs on a background thread and
 * always answers on the main thread, with a human-readable message when something fails.
 */
public final class ApiClient {

    public interface Callback<T> {
        void onSuccess(T result);

        void onError(String message);
    }

    private static final ExecutorService IO = Executors.newFixedThreadPool(2);
    private static final Handler MAIN = new Handler(Looper.getMainLooper());

    private ApiClient() {
    }

    /** User-Agent sent with every request, e.g. "PawsMap/1.0 (Android 16; Google Pixel 10 Pro)". */
    public static String userAgent() {
        return "PawsMap/1.0 (Android " + Build.VERSION.RELEASE + "; "
                + Build.MANUFACTURER + " " + Build.MODEL + ")";
    }

    /** Device information stored with each report. */
    public static String deviceInfo() {
        return Build.MANUFACTURER + " " + Build.MODEL + "; Android " + Build.VERSION.RELEASE
                + " (API " + Build.VERSION.SDK_INT + "); PawsMap 1.0";
    }

    // ------------------------------------------------------------------ download markers

    public static void fetchReports(Context context, Callback<List<Report>> callback) {
        final String base = ServerConfig.baseUrl(context);
        final String friendlyOffline = context.getString(R.string.err_unreachable);
        final String friendlyBad = context.getString(R.string.err_bad_response);
        IO.execute(() -> {
            try {
                Result r = request("GET", base + "/api/get_reports.php", null);
                JSONObject json = new JSONObject(r.body);
                if (r.code == 200 && json.optBoolean("success")) {
                    JSONArray arr = json.getJSONArray("reports");
                    List<Report> list = new ArrayList<>();
                    for (int i = 0; i < arr.length(); i++) {
                        list.add(Report.fromJson(arr.getJSONObject(i)));
                    }
                    postSuccess(callback, list);
                } else {
                    postError(callback, json.optString("message", "Server error (" + r.code + ")"));
                }
            } catch (UnknownHostException | SocketTimeoutException e) {
                postError(callback, friendlyOffline);
            } catch (JSONException e) {
                postError(callback, friendlyBad);
            } catch (IOException e) {
                postError(callback, friendlyOffline);
            } catch (RuntimeException e) {
                postError(callback, friendlyBad);
            }
        });
    }

    // ------------------------------------------------------------------ send a report

    public static void submitReport(Context context, Map<String, String> fields, Callback<String> callback) {
        final String base = ServerConfig.baseUrl(context);
        final String friendlyOffline = context.getString(R.string.err_unreachable);
        final String friendlyBad = context.getString(R.string.err_bad_response);
        IO.execute(() -> {
            try {
                StringBuilder form = new StringBuilder();
                for (Map.Entry<String, String> e : fields.entrySet()) {
                    if (form.length() > 0) {
                        form.append('&');
                    }
                    form.append(URLEncoder.encode(e.getKey(), "UTF-8"))
                            .append('=')
                            .append(URLEncoder.encode(e.getValue(), "UTF-8"));
                }
                Result r = request("POST", base + "/api/add_report.php", form.toString());
                JSONObject json = new JSONObject(r.body);
                if ((r.code == 200 || r.code == 201) && json.optBoolean("success")) {
                    postSuccess(callback, json.optString("message", "Report saved."));
                } else {
                    postError(callback, json.optString("message", "Server error (" + r.code + ")"));
                }
            } catch (UnknownHostException | SocketTimeoutException e) {
                postError(callback, friendlyOffline);
            } catch (JSONException e) {
                postError(callback, friendlyBad);
            } catch (IOException e) {
                postError(callback, friendlyOffline);
            } catch (RuntimeException e) {
                postError(callback, friendlyBad);
            }
        });
    }

    // ------------------------------------------------------------------ plumbing

    private static final class Result {
        final int code;
        final String body;

        Result(int code, String body) {
            this.code = code;
            this.body = body;
        }
    }

    private static Result request(String method, String address, String formBody) throws IOException {
        HttpURLConnection c = (HttpURLConnection) new URL(address).openConnection();
        try {
            c.setRequestMethod(method);
            c.setConnectTimeout(10_000);
            c.setReadTimeout(15_000);
            c.setRequestProperty("User-Agent", userAgent());
            c.setRequestProperty("Accept", "application/json");
            if (formBody != null) {
                byte[] bytes = formBody.getBytes(StandardCharsets.UTF_8);
                c.setDoOutput(true);
                c.setFixedLengthStreamingMode(bytes.length);
                c.setRequestProperty("Content-Type", "application/x-www-form-urlencoded; charset=UTF-8");
                try (OutputStream out = c.getOutputStream()) {
                    out.write(bytes);
                }
            }
            int code = c.getResponseCode();
            InputStream in = code >= 400 ? c.getErrorStream() : c.getInputStream();
            return new Result(code, readAll(in));
        } finally {
            c.disconnect();
        }
    }

    private static String readAll(InputStream in) throws IOException {
        if (in == null) {
            return "";
        }
        try (InputStream stream = in; ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            byte[] buf = new byte[4096];
            int n;
            while ((n = stream.read(buf)) != -1) {
                out.write(buf, 0, n);
            }
            return out.toString("UTF-8");
        }
    }

    private static <T> void postSuccess(Callback<T> cb, T value) {
        MAIN.post(() -> cb.onSuccess(value));
    }

    private static <T> void postError(Callback<T> cb, String message) {
        MAIN.post(() -> cb.onError(message));
    }
}
