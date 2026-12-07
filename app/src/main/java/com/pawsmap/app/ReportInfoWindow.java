package com.pawsmap.app;

import android.view.LayoutInflater;
import android.view.View;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.core.content.ContextCompat;

import com.google.android.gms.maps.GoogleMap;
import com.google.android.gms.maps.model.Marker;

/** Pop-up shown when a marker is tapped: category, description, reporter name, date reported. */
public class ReportInfoWindow implements GoogleMap.InfoWindowAdapter {

    private final LayoutInflater inflater;

    public ReportInfoWindow(LayoutInflater inflater) {
        this.inflater = inflater;
    }

    @Override
    public View getInfoWindow(Marker marker) {
        return null;   // use the default window frame, fill it with getInfoContents()
    }

    @Override
    public View getInfoContents(Marker marker) {
        Object tag = marker.getTag();
        if (!(tag instanceof Report)) {
            return null;
        }
        Report r = (Report) tag;
        View v = inflater.inflate(R.layout.info_window, null);

        ImageView icon = v.findViewById(R.id.ivCategory);
        icon.setImageResource(Category.markerRes(r.category));

        TextView category = v.findViewById(R.id.tvCategory);
        category.setText(r.category);
        category.setTextColor(ContextCompat.getColor(v.getContext(), Category.textColorRes(r.category)));

        ((TextView) v.findViewById(R.id.tvDescription)).setText(r.description);
        ((TextView) v.findViewById(R.id.tvReporter))
                .setText(v.getContext().getString(R.string.info_reported_by, r.username));
        ((TextView) v.findViewById(R.id.tvDate))
                .setText(v.getContext().getString(R.string.info_date, r.prettyDate()));
        return v;
    }
}
