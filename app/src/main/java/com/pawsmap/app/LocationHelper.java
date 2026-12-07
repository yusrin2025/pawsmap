package com.pawsmap.app;

import android.Manifest;
import android.annotation.SuppressLint;
import android.content.Context;
import android.content.pm.PackageManager;
import android.location.Location;

import androidx.core.content.ContextCompat;

import com.google.android.gms.location.FusedLocationProviderClient;
import com.google.android.gms.location.LocationServices;
import com.google.android.gms.location.Priority;
import com.google.android.gms.tasks.CancellationTokenSource;

/** Gets the phone's current GPS position (Fused Location Provider). */
public final class LocationHelper {

    public interface Listener {
        void onLocation(Location location);

        void onFailure(String message);
    }

    private LocationHelper() {
    }

    public static boolean hasPermission(Context context) {
        return ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION)
                == PackageManager.PERMISSION_GRANTED
                || ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION)
                == PackageManager.PERMISSION_GRANTED;
    }

    @SuppressLint("MissingPermission")   // callers check hasPermission() first
    public static void getCurrent(Context context, Listener listener) {
        if (!hasPermission(context)) {
            listener.onFailure(context.getString(R.string.perm_denied));
            return;
        }
        final Context app = context.getApplicationContext();
        FusedLocationProviderClient client = LocationServices.getFusedLocationProviderClient(app);
        CancellationTokenSource cancel = new CancellationTokenSource();
        client.getCurrentLocation(Priority.PRIORITY_HIGH_ACCURACY, cancel.getToken())
                .addOnSuccessListener(location -> {
                    if (location != null) {
                        listener.onLocation(location);
                    } else {
                        client.getLastLocation()
                                .addOnSuccessListener(last -> {
                                    if (last != null) {
                                        listener.onLocation(last);
                                    } else {
                                        listener.onFailure(app.getString(R.string.err_no_gps));
                                    }
                                })
                                .addOnFailureListener(e -> listener.onFailure(app.getString(R.string.err_no_gps)));
                    }
                })
                .addOnFailureListener(e -> listener.onFailure(app.getString(R.string.err_no_gps)));
    }
}
