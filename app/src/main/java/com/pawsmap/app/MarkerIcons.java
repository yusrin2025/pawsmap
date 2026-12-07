package com.pawsmap.app;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.drawable.Drawable;

import androidx.annotation.DrawableRes;
import androidx.core.content.ContextCompat;

import com.google.android.gms.maps.model.BitmapDescriptor;
import com.google.android.gms.maps.model.BitmapDescriptorFactory;

/** Turns the vector pins in res/drawable into map marker icons. */
public final class MarkerIcons {

    private MarkerIcons() {
    }

    public static BitmapDescriptor fromVector(Context context, @DrawableRes int resId, int sizeDp) {
        Drawable d = ContextCompat.getDrawable(context, resId);
        if (d == null) {
            return BitmapDescriptorFactory.defaultMarker();
        }
        float density = context.getResources().getDisplayMetrics().density;
        int px = Math.round(sizeDp * density);
        Bitmap bitmap = Bitmap.createBitmap(px, px, Bitmap.Config.ARGB_8888);
        Canvas canvas = new Canvas(bitmap);
        d.setBounds(0, 0, px, px);
        d.draw(canvas);
        return BitmapDescriptorFactory.fromBitmap(bitmap);
    }
}
