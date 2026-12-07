package com.pawsmap.app;

import org.json.JSONException;
import org.json.JSONObject;

import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

/** One stray-animal report downloaded from the server. */
public final class Report {

    public final int id;
    public final String username;
    public final String category;
    public final String description;
    public final double latitude;
    public final double longitude;
    public final String locationName;
    public final String createdAt;   // "yyyy-MM-dd HH:mm:ss" as sent by the server

    public Report(int id, String username, String category, String description,
                  double latitude, double longitude, String locationName, String createdAt) {
        this.id = id;
        this.username = username;
        this.category = category;
        this.description = description;
        this.latitude = latitude;
        this.longitude = longitude;
        this.locationName = locationName;
        this.createdAt = createdAt;
    }

    public static Report fromJson(JSONObject o) throws JSONException {
        return new Report(
                o.getInt("id"),
                o.optString("username", "Unknown"),
                o.getString("category"),
                o.optString("description", ""),
                o.getDouble("latitude"),
                o.getDouble("longitude"),
                o.optString("location_name", ""),
                o.optString("created_at", ""));
    }

    /** "4 Dec 2026, 7:30 PM" - falls back to the raw text if it cannot be parsed. */
    public String prettyDate() {
        try {
            Date d = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.US).parse(createdAt);
            if (d != null) {
                return new SimpleDateFormat("d MMM yyyy, h:mm a", Locale.getDefault()).format(d);
            }
        } catch (ParseException ignored) {
            // use raw text below
        }
        return createdAt;
    }
}
