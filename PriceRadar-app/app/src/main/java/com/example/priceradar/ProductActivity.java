package com.example.priceradar;

import android.os.Bundle;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;

import com.bumptech.glide.Glide;
import com.bumptech.glide.load.resource.bitmap.CenterCrop;
import com.bumptech.glide.load.resource.bitmap.RoundedCorners;
import com.bumptech.glide.request.RequestOptions;
import com.github.mikephil.charting.charts.LineChart;
import com.github.mikephil.charting.components.XAxis;
import com.github.mikephil.charting.data.Entry;
import com.github.mikephil.charting.data.LineData;
import com.github.mikephil.charting.data.LineDataSet;
import com.github.mikephil.charting.formatter.ValueFormatter;
import com.google.firebase.firestore.DocumentReference;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.Query;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;

public class ProductActivity extends AppCompatActivity {
    private ImageView productImage;
    private TextView productTitle;
    private TextView currentPrice;
    private LineChart priceChart;
    private FirebaseFirestore db;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_product);

        productImage = findViewById(R.id.productImage);
        productTitle = findViewById(R.id.productTitle);
        currentPrice = findViewById(R.id.currentPrice);
        priceChart = findViewById(R.id.priceChart);
        db = FirebaseFirestore.getInstance();

        setupChart();

        PriceMarkerView marker = new PriceMarkerView(this);
        marker.setChartView(priceChart);
        priceChart.setMarker(marker);

        String productId = getIntent().getStringExtra("productId");
        if (productId == null) {
            Toast.makeText(this, "Invalid product", Toast.LENGTH_SHORT).show();
            finish();
            return;
        }

        fetchProductData(productId);
    }

    private void setupChart() {
        priceChart.getDescription().setEnabled(false);
        priceChart.setTouchEnabled(true);
        priceChart.setPinchZoom(true);
        priceChart.getLegend().setEnabled(false);

        priceChart.getAxisRight().setEnabled(false);
        priceChart.getAxisLeft().setDrawGridLines(false);
        priceChart.getAxisLeft().setTextColor(getResources().getColor(R.color.muted_white));
        //priceChart.getAxisLeft().setValueFormatter(new AbbrValueFormatter());

        XAxis xAxis = priceChart.getXAxis();
        xAxis.setPosition(XAxis.XAxisPosition.BOTTOM);
        xAxis.setDrawGridLines(false);
        xAxis.setTextColor(getResources().getColor(R.color.muted_white));

        xAxis.setValueFormatter(new ValueFormatter() {
            private final SimpleDateFormat sdf = new SimpleDateFormat("HH:mm", Locale.getDefault());
            @Override
            public String getFormattedValue(float value) {
                return sdf.format(new Date((long) value));
            }
        });
    }

    private void fetchProductData(String productId) {
        DocumentReference productRef = db.collection("products").document(productId);

        productRef.get().addOnSuccessListener(doc -> {
            if (doc.exists()) {
                Product product = doc.toObject(Product.class);
                if (product != null) {
                    product.setId(doc.getId());
                    updateProductUI(product);
                    fetchPriceHistory(productId, product);
                }
            } else {
                Toast.makeText(this, "Product not found", Toast.LENGTH_SHORT).show();
                finish();
            }
        }).addOnFailureListener(e -> {
            Toast.makeText(this, "Failed to fetch product", Toast.LENGTH_SHORT).show();
        });
    }

    private void updateProductUI(Product product) {
        productTitle.setText(product.getTitle());
        currentPrice.setText(String.format("₹ %.2f", product.getCurrentPrice()));

        int cornerRadius = 35;
        RequestOptions requestOptions = new RequestOptions()
                .transforms(new CenterCrop(), new RoundedCorners(cornerRadius));

        Glide.with(this)
                .load(product.getImageUrl())
                .apply(requestOptions)
                .into(productImage);
    }

    private void fetchPriceHistory(String productId, Product product) {
        db.collection("products")
                .document(productId)
                .collection("priceHistory")
                .orderBy("timestamp", Query.Direction.ASCENDING)
                .get()
                .addOnSuccessListener(snapshot -> {
                    List<Product.PriceEntry> history = new ArrayList<>();
                    for (DocumentSnapshot doc : snapshot.getDocuments()) {
                        Product.PriceEntry entry = doc.toObject(Product.PriceEntry.class);
                        if (entry != null) history.add(entry);
                    }

                    //If no history, use current price as single entry
                    if (history.isEmpty()) {
                        Product.PriceEntry entry = new Product.PriceEntry();
                        entry.setTimestamp(new Date());
                        entry.setPrice(product.getCurrentPrice());
                        history.add(entry);
                    }

                    loadPriceData(history);
                })
                .addOnFailureListener(e -> {
                    Toast.makeText(this, "Failed to fetch price history", Toast.LENGTH_SHORT).show();
                });
    }

    private void loadPriceData(List<Product.PriceEntry> priceHistory) {
        ArrayList<Entry> entries = new ArrayList<>();
        for (Product.PriceEntry p : priceHistory) {
            entries.add(new Entry(p.getTimestamp().getTime(), p.getPrice()));
        }

        LineDataSet dataSet = new LineDataSet(entries, "Price History");
        dataSet.setColor(getResources().getColor(android.R.color.holo_blue_dark));
        dataSet.setLineWidth(2f);
        dataSet.setCircleRadius(3f);
        dataSet.setDrawValues(false);

        priceChart.setData(new LineData(dataSet));
        priceChart.invalidate();
    }
}