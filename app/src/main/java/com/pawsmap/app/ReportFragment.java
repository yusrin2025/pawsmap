package com.pawsmap.app;

import android.content.Context;
import android.location.Address;
import android.location.Geocoder;
import android.location.Location;
import android.os.Bundle;
import android.view.View;
import android.view.inputmethod.InputMethodManager;
import android.widget.EditText;
import android.widget.RadioGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.progressindicator.LinearProgressIndicator;
import com.google.android.material.snackbar.Snackbar;
import com.google.android.material.textfield.TextInputLayout;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * Crowdsourcing: send a stray-animal report from the user's current location.
 * GPS position and device information are added automatically (never typed by hand).
 */
public class ReportFragment extends Fragment {

    private static final int NAME_MIN = 2, NAME_MAX = 30;
    private static final int DESC_MIN = 10, DESC_MAX = 500;

    private TextInputLayout tilName, tilDescription;
    private EditText etName, etDescription;
    private RadioGroup rgCategory;
    private TextView tvCategoryHint, tvCategoryError, tvLocation;
    private LinearProgressIndicator progress;
    private View btnSubmit;

    private Location currentLocation;
    private String placeName = "";
    private final ExecutorService geocodeThread = Executors.newSingleThreadExecutor();

    public ReportFragment() {
        super(R.layout.fragment_report);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        tilName = view.findViewById(R.id.tilName);
        tilDescription = view.findViewById(R.id.tilDescription);
        etName = view.findViewById(R.id.etName);
        etDescription = view.findViewById(R.id.etDescription);
        rgCategory = view.findViewById(R.id.rgCategory);
        tvCategoryHint = view.findViewById(R.id.tvCategoryHint);
        tvCategoryError = view.findViewById(R.id.tvCategoryError);
        tvLocation = view.findViewById(R.id.tvLocation);
        progress = view.findViewById(R.id.progress);
        btnSubmit = view.findViewById(R.id.btnSubmit);

        etName.setText(ServerConfig.savedUsername(requireContext()));

        rgCategory.setOnCheckedChangeListener((group, checkedId) -> {
            tvCategoryError.setVisibility(View.GONE);
            if (checkedId == R.id.rbHelp) {
                tvCategoryHint.setText(R.string.cat_help_desc);
            } else if (checkedId == R.id.rbFeed) {
                tvCategoryHint.setText(R.string.cat_feed_desc);
            } else if (checkedId == R.id.rbAdopt) {
                tvCategoryHint.setText(R.string.cat_adopt_desc);
            }
        });

        view.findViewById(R.id.btnRefreshLocation).setOnClickListener(v -> refreshLocation());
        btnSubmit.setOnClickListener(v -> submit());

        refreshLocation();
    }

    @Override
    public void onHiddenChanged(boolean hidden) {
        super.onHiddenChanged(hidden);
        if (!hidden) {
            refreshLocation();   // new GPS fix whenever the user opens this page
        }
    }

    // ------------------------------------------------------------------ GPS

    private void refreshLocation() {
        if (!isAdded()) {
            return;
        }
        tvLocation.setText(R.string.location_finding);
        ((MainActivity) requireActivity()).withLocationPermission(() ->
                LocationHelper.getCurrent(requireContext(), new LocationHelper.Listener() {
                    @Override
                    public void onLocation(Location location) {
                        if (!isAdded()) {
                            return;
                        }
                        currentLocation = location;
                        placeName = "";
                        showLocation();
                        lookUpPlaceName(location);
                    }

                    @Override
                    public void onFailure(String message) {
                        if (!isAdded()) {
                            return;
                        }
                        currentLocation = null;
                        tvLocation.setText(message);
                    }
                }));
    }

    private void showLocation() {
        if (currentLocation == null) {
            return;
        }
        String coords = String.format(Locale.US, "%.6f, %.6f",
                currentLocation.getLatitude(), currentLocation.getLongitude());
        tvLocation.setText(placeName.isEmpty() ? coords : placeName + "\n" + coords);
    }

    /** Best-effort readable place name (street / town). Failure is fine: the GPS numbers are sent anyway. */
    @SuppressWarnings("deprecation")
    private void lookUpPlaceName(Location location) {
        final Context app = requireContext().getApplicationContext();
        geocodeThread.execute(() -> {
            String name = "";
            try {
                if (Geocoder.isPresent()) {
                    List<Address> list = new Geocoder(app, Locale.getDefault())
                            .getFromLocation(location.getLatitude(), location.getLongitude(), 1);
                    if (list != null && !list.isEmpty()) {
                        Address a = list.get(0);
                        name = a.getMaxAddressLineIndex() >= 0 && a.getAddressLine(0) != null
                                ? a.getAddressLine(0) : "";
                    }
                }
            } catch (Exception ignored) {
                // no network / no geocoder: keep coordinates only
            }
            final String result = name;
            View v = getView();
            if (v != null) {
                v.post(() -> {
                    if (isAdded() && currentLocation == location) {
                        placeName = result;
                        showLocation();
                    }
                });
            }
        });
    }

    // ------------------------------------------------------------------ validate + send

    private void submit() {
        tilName.setError(null);
        tilDescription.setError(null);
        tvCategoryError.setVisibility(View.GONE);

        String name = etName.getText().toString().trim();
        String description = etDescription.getText().toString().trim();
        int checked = rgCategory.getCheckedRadioButtonId();

        boolean valid = true;
        if (name.length() < NAME_MIN || name.length() > NAME_MAX) {
            tilName.setError(getString(R.string.err_name));
            valid = false;
        }
        if (checked == -1) {
            tvCategoryError.setVisibility(View.VISIBLE);
            valid = false;
        }
        if (description.length() < DESC_MIN || description.length() > DESC_MAX) {
            tilDescription.setError(getString(R.string.err_description, DESC_MIN, DESC_MAX));
            valid = false;
        }
        if (!valid) {
            return;
        }

        if (currentLocation == null) {
            Snackbar.make(requireView(), R.string.err_no_gps_yet, Snackbar.LENGTH_LONG)
                    .setAction(R.string.retry, v -> refreshLocation())
                    .show();
            return;
        }

        final String category = checked == R.id.rbFeed ? Category.FEEDING_SPOT
                : checked == R.id.rbAdopt ? Category.ADOPTION : Category.NEEDS_HELP;
        final double lat = currentLocation.getLatitude();
        final double lng = currentLocation.getLongitude();

        Map<String, String> fields = new LinkedHashMap<>();
        fields.put("username", name);
        fields.put("category", category);
        fields.put("description", description);
        fields.put("latitude", String.format(Locale.US, "%.6f", lat));
        fields.put("longitude", String.format(Locale.US, "%.6f", lng));
        fields.put("location_name", placeName);
        fields.put("device_info", ApiClient.deviceInfo());

        hideKeyboard();
        setSending(true);
        ApiClient.submitReport(requireContext(), fields, new ApiClient.Callback<String>() {
            @Override
            public void onSuccess(String message) {
                if (!isAdded()) {
                    return;
                }
                setSending(false);
                ServerConfig.saveUsername(requireContext(), name);
                etDescription.setText("");
                rgCategory.clearCheck();
                tvCategoryHint.setText(R.string.cat_hint_default);
                new MaterialAlertDialogBuilder(requireContext())
                        .setTitle(R.string.report_sent_title)
                        .setMessage(R.string.report_sent_message)
                        .setCancelable(false)
                        .setPositiveButton(R.string.show_on_map, (d, w) ->
                                ((MainActivity) requireActivity()).showMapAfterReport(lat, lng))
                        .show();
            }

            @Override
            public void onError(String message) {
                if (!isAdded()) {
                    return;
                }
                setSending(false);
                Snackbar.make(requireView(), getString(R.string.report_failed, message),
                                Snackbar.LENGTH_INDEFINITE)
                        .setAction(R.string.retry, v -> submit())
                        .show();
            }
        });
    }

    private void setSending(boolean sending) {
        progress.setVisibility(sending ? View.VISIBLE : View.GONE);
        btnSubmit.setEnabled(!sending);
    }

    private void hideKeyboard() {
        View focus = requireActivity().getCurrentFocus();
        if (focus != null) {
            InputMethodManager imm = (InputMethodManager)
                    requireContext().getSystemService(Context.INPUT_METHOD_SERVICE);
            if (imm != null) {
                imm.hideSoftInputFromWindow(focus.getWindowToken(), 0);
            }
            focus.clearFocus();
        }
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        geocodeThread.shutdownNow();
    }
}
