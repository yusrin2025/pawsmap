package com.pawsmap.app;

import android.annotation.SuppressLint;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.View;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

import com.google.android.gms.maps.CameraUpdateFactory;
import com.google.android.gms.maps.GoogleMap;
import com.google.android.gms.maps.OnMapReadyCallback;
import com.google.android.gms.maps.SupportMapFragment;
import com.google.android.gms.maps.model.BitmapDescriptor;
import com.google.android.gms.maps.model.LatLng;
import com.google.android.gms.maps.model.Marker;
import com.google.android.gms.maps.model.MarkerOptions;
import com.google.android.material.snackbar.Snackbar;

import java.text.DateFormat;
import java.util.Date;
import java.util.List;

/**
 * Google Map showing the user's location and one marker per report downloaded from the server.
 */
public class MapFragment extends Fragment implements OnMapReadyCallback {

    private static final long AUTO_REFRESH_MS = 30_000;

    private GoogleMap map;
    private BitmapDescriptor iconHelp, iconFeed, iconAdopt;
    private TextView tvStatus;
    private boolean centeredOnUser = false;
    private boolean loading = false;
    private String lastSignature = "";
    private LatLng pendingFocus = null;

    private final Handler handler = new Handler(Looper.getMainLooper());
    private final Runnable autoRefresh = new Runnable() {
        @Override
        public void run() {
            loadReports(false);
            handler.postDelayed(this, AUTO_REFRESH_MS);
        }
    };

    public MapFragment() {
        super(R.layout.fragment_map);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        tvStatus = view.findViewById(R.id.tvMapStatus);
        view.findViewById(R.id.fabReport).setOnClickListener(v ->
                ((MainActivity) requireActivity()).openReport());

        SupportMapFragment mapFragment =
                (SupportMapFragment) getChildFragmentManager().findFragmentById(R.id.map);
        if (mapFragment != null) {
            mapFragment.getMapAsync(this);
        }
    }

    @Override
    public void onMapReady(@NonNull GoogleMap googleMap) {
        map = googleMap;
        iconHelp = MarkerIcons.fromVector(requireContext(), R.drawable.marker_help, 44);
        iconFeed = MarkerIcons.fromVector(requireContext(), R.drawable.marker_feed, 44);
        iconAdopt = MarkerIcons.fromVector(requireContext(), R.drawable.marker_adopt, 44);

        map.getUiSettings().setZoomControlsEnabled(true);
        map.getUiSettings().setMapToolbarEnabled(false);
        map.setPadding(0, 0, 0, 0);
        map.setInfoWindowAdapter(new ReportInfoWindow(getLayoutInflater()));

        // Starting view = whole of Malaysia until the GPS position arrives (not marker data)
        map.moveCamera(CameraUpdateFactory.newLatLngZoom(new LatLng(4.2105, 101.9758), 5.5f));

        ((MainActivity) requireActivity()).withLocationPermission(this::enableMyLocation);
        loadReports(true);
    }

    @SuppressLint("MissingPermission")   // only called after the permission is granted
    private void enableMyLocation() {
        if (map == null || !isAdded()) {
            return;
        }
        try {
            map.setMyLocationEnabled(true);
        } catch (SecurityException e) {
            return;
        }
        LocationHelper.getCurrent(requireContext(), new LocationHelper.Listener() {
            @Override
            public void onLocation(android.location.Location location) {
                if (map != null && !centeredOnUser && pendingFocus == null) {
                    centeredOnUser = true;
                    map.animateCamera(CameraUpdateFactory.newLatLngZoom(
                            new LatLng(location.getLatitude(), location.getLongitude()), 15f));
                }
            }

            @Override
            public void onFailure(String message) {
                // The blue dot may still appear later; reports are shown regardless.
            }
        });
    }

    // ------------------------------------------------------------------ markers from the server

    /** Download the reports and (re)draw the markers. {@code userAction} = show errors loudly. */
    public void loadReports(boolean userAction) {
        if (!isAdded() || loading) {
            return;
        }
        loading = true;
        if (userAction) {
            tvStatus.setText(R.string.map_status_loading);
        }
        ApiClient.fetchReports(requireContext(), new ApiClient.Callback<List<Report>>() {
            @Override
            public void onSuccess(List<Report> reports) {
                loading = false;
                if (!isAdded()) {
                    return;
                }
                drawMarkers(reports);
                String time = DateFormat.getTimeInstance(DateFormat.SHORT).format(new Date());
                tvStatus.setText(getString(R.string.map_status_ok, reports.size(), time));
            }

            @Override
            public void onError(String message) {
                loading = false;
                if (!isAdded()) {
                    return;
                }
                tvStatus.setText(R.string.map_status_offline);
                if (userAction && getView() != null) {
                    Snackbar.make(getView(), message, Snackbar.LENGTH_INDEFINITE)
                            .setAction(R.string.retry, v -> loadReports(true))
                            .show();
                }
            }
        });
    }

    /** Called after a new report was sent: reload, then zoom to where it was reported. */
    public void reloadAndFocus(double lat, double lng) {
        pendingFocus = new LatLng(lat, lng);
        lastSignature = "";     // force a redraw
        loading = false;
        loadReports(true);
    }

    private void drawMarkers(List<Report> reports) {
        if (map == null) {
            return;
        }
        StringBuilder sig = new StringBuilder();
        for (Report r : reports) {
            sig.append(r.id).append(',');
        }
        if (!sig.toString().equals(lastSignature)) {   // keep open info windows when nothing changed
            lastSignature = sig.toString();
            map.clear();
            for (Report r : reports) {
                Marker m = map.addMarker(new MarkerOptions()
                        .position(new LatLng(r.latitude, r.longitude))
                        .title(r.category)
                        .icon(iconFor(r.category))
                        .anchor(0.5f, 1f));
                if (m != null) {
                    m.setTag(r);
                }
            }
        }
        if (pendingFocus != null) {
            map.animateCamera(CameraUpdateFactory.newLatLngZoom(pendingFocus, 17f));
            pendingFocus = null;
        }
    }

    private BitmapDescriptor iconFor(String category) {
        if (Category.FEEDING_SPOT.equals(category)) {
            return iconFeed;
        } else if (Category.ADOPTION.equals(category)) {
            return iconAdopt;
        }
        return iconHelp;
    }

    // ------------------------------------------------------------------ lifecycle

    @Override
    public void onResume() {
        super.onResume();
        if (!isHidden()) {
            startAutoRefresh();
        }
    }

    @Override
    public void onPause() {
        super.onPause();
        handler.removeCallbacks(autoRefresh);
    }

    @Override
    public void onHiddenChanged(boolean hidden) {
        super.onHiddenChanged(hidden);
        if (hidden) {
            handler.removeCallbacks(autoRefresh);
        } else {
            startAutoRefresh();
        }
    }

    private void startAutoRefresh() {
        handler.removeCallbacks(autoRefresh);
        handler.postDelayed(autoRefresh, AUTO_REFRESH_MS);
        if (map != null) {
            loadReports(false);
        }
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        handler.removeCallbacks(autoRefresh);
        map = null;
    }
}
