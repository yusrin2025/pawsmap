package com.pawsmap.app;

import android.content.Context;
import android.content.SharedPreferences;

/**
 * Where the server lives. The default comes from res/values/server_config.xml and can be
 * changed inside the app (menu > Server address), so a new hosting URL never needs a rebuild.
 */
public final class ServerConfig {

    private static final String PREFS = "pawsmap_prefs";
    private static final String KEY_SERVER = "server_url";
    private static final String KEY_USERNAME = "username";

    private ServerConfig() {
    }

    private static SharedPreferences prefs(Context c) {
        return c.getApplicationContext().getSharedPreferences(PREFS, Context.MODE_PRIVATE);
    }

    /** Server base URL without a trailing slash, e.g. https://example.com/pawsmap */
    public static String baseUrl(Context c) {
        String url = prefs(c).getString(KEY_SERVER, c.getString(R.string.server_base_url));
        if (url == null) {
            url = "";
        }
        url = url.trim();
        while (url.endsWith("/")) {
            url = url.substring(0, url.length() - 1);
        }
        return url;
    }

    public static void saveBaseUrl(Context c, String url) {
        prefs(c).edit().putString(KEY_SERVER, url == null ? "" : url.trim()).apply();
    }

    public static String savedUsername(Context c) {
        return prefs(c).getString(KEY_USERNAME, "");
    }

    public static void saveUsername(Context c, String name) {
        prefs(c).edit().putString(KEY_USERNAME, name).apply();
    }
}
