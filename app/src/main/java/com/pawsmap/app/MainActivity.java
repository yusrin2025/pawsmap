package com.pawsmap.app;

import android.Manifest;
import android.os.Bundle;
import android.text.InputType;
import android.view.LayoutInflater;
import android.view.Menu;
import android.view.MenuItem;
import android.view.View;
import android.widget.EditText;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.app.AppCompatDelegate;
import androidx.appcompat.widget.Toolbar;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.fragment.app.Fragment;
import androidx.fragment.app.FragmentManager;
import androidx.fragment.app.FragmentTransaction;

import com.google.android.material.bottomnavigation.BottomNavigationView;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.snackbar.Snackbar;
import com.google.android.material.textfield.TextInputLayout;

import java.util.ArrayList;
import java.util.List;

public class MainActivity extends AppCompatActivity {

    private static final String TAG_MAP = "map";
    private static final String TAG_REPORT = "report";
    private static final String TAG_ABOUT = "about";

    private BottomNavigationView bottomNav;
    private MapFragment mapFragment;
    private ReportFragment reportFragment;
    private AboutFragment aboutFragment;

    /** Work waiting for the location permission dialog. */
    private final List<Runnable> pendingAfterPermission = new ArrayList<>();

    private final ActivityResultLauncher<String[]> permissionLauncher =
            registerForActivityResult(new ActivityResultContracts.RequestMultiplePermissions(), result -> {
                boolean granted = Boolean.TRUE.equals(result.get(Manifest.permission.ACCESS_FINE_LOCATION))
                        || Boolean.TRUE.equals(result.get(Manifest.permission.ACCESS_COARSE_LOCATION));
                List<Runnable> work = new ArrayList<>(pendingAfterPermission);
                pendingAfterPermission.clear();
                if (granted) {
                    for (Runnable r : work) {
                        r.run();
                    }
                } else {
                    Snackbar.make(findViewById(R.id.root), R.string.perm_denied, Snackbar.LENGTH_LONG).show();
                }
            });

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        // Keep the colour-blind-safe light theme whatever the phone's dark mode says
        AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_NO);
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        Toolbar toolbar = findViewById(R.id.toolbar);
        setSupportActionBar(toolbar);

        bottomNav = findViewById(R.id.bottomNav);

        // Keyboard open: lift the content above it and hide the menu bar
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.root), (v, insets) -> {
            boolean imeVisible = insets.isVisible(WindowInsetsCompat.Type.ime());
            int imeBottom = insets.getInsets(WindowInsetsCompat.Type.ime()).bottom;
            v.setPadding(0, 0, 0, imeVisible ? imeBottom : 0);
            bottomNav.setVisibility(imeVisible ? View.GONE : View.VISIBLE);
            return insets;
        });

        // Pages
        FragmentManager fm = getSupportFragmentManager();
        if (savedInstanceState == null) {
            mapFragment = new MapFragment();
            reportFragment = new ReportFragment();
            aboutFragment = new AboutFragment();
            fm.beginTransaction()
                    .add(R.id.container, mapFragment, TAG_MAP)
                    .add(R.id.container, reportFragment, TAG_REPORT)
                    .add(R.id.container, aboutFragment, TAG_ABOUT)
                    .hide(reportFragment)
                    .hide(aboutFragment)
                    .commit();
        } else {
            mapFragment = (MapFragment) fm.findFragmentByTag(TAG_MAP);
            reportFragment = (ReportFragment) fm.findFragmentByTag(TAG_REPORT);
            aboutFragment = (AboutFragment) fm.findFragmentByTag(TAG_ABOUT);
        }

        // Menu bar: Map | Report | About
        bottomNav.setOnItemSelectedListener(item -> {
            int id = item.getItemId();
            if (id == R.id.nav_report) {
                showPage(reportFragment);
            } else if (id == R.id.nav_about) {
                showPage(aboutFragment);
            } else {
                showPage(mapFragment);
            }
            return true;
        });
    }

    private void showPage(Fragment target) {
        FragmentTransaction t = getSupportFragmentManager().beginTransaction();
        for (Fragment f : new Fragment[]{mapFragment, reportFragment, aboutFragment}) {
            if (f == target) {
                t.show(f);
            } else {
                t.hide(f);
            }
        }
        t.commit();
    }

    // ------------------------------------------------------------------ called by the fragments

    /** Runs {@code onGranted} now if location is allowed, otherwise after the permission dialog. */
    public void withLocationPermission(Runnable onGranted) {
        if (LocationHelper.hasPermission(this)) {
            onGranted.run();
            return;
        }
        pendingAfterPermission.add(onGranted);
        permissionLauncher.launch(new String[]{
                Manifest.permission.ACCESS_FINE_LOCATION,
                Manifest.permission.ACCESS_COARSE_LOCATION});
    }

    public void openReport() {
        bottomNav.setSelectedItemId(R.id.nav_report);
    }

    /** After a report is sent: go back to the map, reload markers and zoom to the new one. */
    public void showMapAfterReport(double lat, double lng) {
        bottomNav.setSelectedItemId(R.id.nav_map);
        mapFragment.reloadAndFocus(lat, lng);
    }

    // ------------------------------------------------------------------ toolbar menu

    @Override
    public boolean onCreateOptionsMenu(Menu menu) {
        getMenuInflater().inflate(R.menu.main_menu, menu);
        return true;
    }

    @Override
    public boolean onOptionsItemSelected(MenuItem item) {
        int id = item.getItemId();
        if (id == R.id.action_refresh) {
            mapFragment.loadReports(true);
            return true;
        } else if (id == R.id.action_server) {
            showServerDialog();
            return true;
        }
        return super.onOptionsItemSelected(item);
    }

    private void showServerDialog() {
        View view = LayoutInflater.from(this).inflate(R.layout.dialog_server, null);
        TextInputLayout til = view.findViewById(R.id.tilServer);
        EditText input = view.findViewById(R.id.etServer);
        input.setInputType(InputType.TYPE_TEXT_VARIATION_URI);
        input.setText(ServerConfig.baseUrl(this));

        new MaterialAlertDialogBuilder(this)
                .setTitle(R.string.server_dialog_title)
                .setView(view)
                .setNegativeButton(R.string.cancel, null)
                .setPositiveButton(R.string.save, (d, w) -> {
                    String url = input.getText().toString().trim();
                    if (url.startsWith("http://") || url.startsWith("https://")) {
                        ServerConfig.saveBaseUrl(this, url);
                        mapFragment.loadReports(true);
                    } else {
                        til.setError(getString(R.string.err_server_url));
                        Snackbar.make(findViewById(R.id.root), R.string.err_server_url, Snackbar.LENGTH_LONG).show();
                    }
                })
                .show();
    }
}
