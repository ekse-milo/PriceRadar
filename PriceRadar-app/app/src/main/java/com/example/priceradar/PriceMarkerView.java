package com.example.priceradar;

import android.content.Context;
import android.widget.TextView;

import com.github.mikephil.charting.components.MarkerView;
import com.github.mikephil.charting.data.Entry;
import com.github.mikephil.charting.highlight.Highlight;
import com.github.mikephil.charting.utils.MPPointF;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

public class PriceMarkerView extends MarkerView {

    private final TextView priceText;
    private final SimpleDateFormat sdf = new SimpleDateFormat("dd.MM, HH:mm", Locale.getDefault());

    public PriceMarkerView(Context context) {
        super(context, R.layout.marker_view);
        priceText = findViewById(R.id.markerPrice);
    }

    @Override
    public void refreshContent(Entry e, Highlight highlight) {
        String time = sdf.format(new Date((long) e.getX()));
        String price = String.format("%.0f", e.getY());
        priceText.setText(time + "\n₹" + price);
        super.refreshContent(e, highlight);
    }

    @Override
    public MPPointF getOffset() {
        return new MPPointF(-(getWidth() / 2f), -getHeight());
    }
}