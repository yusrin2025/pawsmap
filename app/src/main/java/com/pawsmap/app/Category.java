package com.pawsmap.app;

import androidx.annotation.ColorRes;
import androidx.annotation.DrawableRes;

/** The three report categories (must match the server's list exactly). */
public final class Category {

    public static final String NEEDS_HELP = "Needs Help";
    public static final String FEEDING_SPOT = "Feeding Spot";
    public static final String ADOPTION = "Up for Adoption";

    private Category() {
    }

    /** Different marker per category: different colour AND different symbol inside the pin. */
    @DrawableRes
    public static int markerRes(String category) {
        if (FEEDING_SPOT.equals(category)) {
            return R.drawable.marker_feed;
        } else if (ADOPTION.equals(category)) {
            return R.drawable.marker_adopt;
        }
        return R.drawable.marker_help;
    }

    /** Dark text colour for the category (readable on white). */
    @ColorRes
    public static int textColorRes(String category) {
        if (FEEDING_SPOT.equals(category)) {
            return R.color.cat_feed_text;
        } else if (ADOPTION.equals(category)) {
            return R.color.cat_adopt_text;
        }
        return R.color.cat_help_text;
    }
}
