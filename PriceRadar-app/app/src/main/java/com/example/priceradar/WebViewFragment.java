package com.example.priceradar;

import android.app.PendingIntent;
import android.content.Intent;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.webkit.WebView;
import android.widget.Button;
import android.widget.EditText;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.app.NotificationCompat;
import androidx.core.app.NotificationManagerCompat;
import androidx.fragment.app.Fragment;
import androidx.navigation.fragment.NavHostFragment;

import com.google.android.material.appbar.MaterialToolbar;
import com.google.android.material.bottomsheet.BottomSheetBehavior;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.DocumentReference;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;

import org.json.JSONObject;

import java.io.IOException;
import java.net.URI;
import java.net.URISyntaxException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Date;
import java.util.HashMap;
import java.util.Map;

import okhttp3.Call;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.Response;

public class WebViewFragment extends Fragment {
    private WebView webView;
    private OkHttpClient client = new OkHttpClient();
    private FirebaseFirestore db;
    private FirebaseAuth auth;
    private String url;
    private EditText notifyPriceField;
    private Button btnTrack;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_web_view, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        btnTrack = view.findViewById(R.id.btn_track);
        webView = view.findViewById(R.id.webView);
        notifyPriceField = view.findViewById(R.id.et_notify_price);
        MaterialToolbar toolbar = view.findViewById(R.id.fragment_toolbar);

        db = FirebaseFirestore.getInstance();
        auth = FirebaseAuth.getInstance();

        url = getArguments() != null ? getArguments().getString("url") : null;
        if (url == null) return;

        toolbar.setTitle(getDomainName(url));
        toolbar.setNavigationOnClickListener(v -> NavHostFragment.findNavController(this).popBackStack());

        webView.getSettings().setJavaScriptEnabled(true);
        webView.loadUrl(url);

        btnTrack.setOnClickListener(v -> fetchAndTrackProduct(url));

        View bottomSheet = view.findViewById(R.id.bottomDrawer);
        View handle = view.findViewById(R.id.handle);
        BottomSheetBehavior<View> bottomSheetBehavior = BottomSheetBehavior.from(bottomSheet);

        bottomSheetBehavior.setState(BottomSheetBehavior.STATE_COLLAPSED);

        bottomSheetBehavior.setPeekHeight(240);
        bottomSheetBehavior.setHideable(false);

        //Animate handle rotation when state changes
        bottomSheetBehavior.addBottomSheetCallback(new BottomSheetBehavior.BottomSheetCallback() {
            @Override
            public void onStateChanged(@NonNull View bottomSheet, int newState) {
                switch (newState) {
                    case BottomSheetBehavior.STATE_EXPANDED:
                        handle.animate().rotation(180f).setDuration(300).start();
                        break;
                    case BottomSheetBehavior.STATE_COLLAPSED:
                        handle.animate().rotation(0f).setDuration(300).start();
                        break;
                }
            }

            @Override
            public void onSlide(@NonNull View bottomSheet, float slideOffset) {
                handle.setRotation(slideOffset * 180f);
                handle.setAlpha(0.7f + 0.3f * slideOffset);
            }
        });
    }

    private void fetchAndTrackProduct(String productUrl) {
        if (productUrl == null || productUrl.isEmpty()) return;

        btnTrack.setEnabled(false); //prevent multiple clicks

        String serverUrl = "http://192.168.1.11:3000/getPrice?url=" + productUrl;

        Request request = new Request.Builder()
                .url(serverUrl)
                .build();

        client.newCall(request).enqueue(new okhttp3.Callback() {
            @Override
            public void onFailure(@NonNull Call call, @NonNull IOException e) {
                e.printStackTrace();
                requireActivity().runOnUiThread(() -> {
                    Toast.makeText(requireContext(), "Failed to fetch product details", Toast.LENGTH_SHORT).show();
                    btnTrack.setEnabled(true);
                });
            }

            @Override
            public void onResponse(@NonNull Call call, @NonNull Response response) throws IOException {
                if (!response.isSuccessful()) {
                    requireActivity().runOnUiThread(() -> {
                        Toast.makeText(requireContext(), "Failed to fetch product details", Toast.LENGTH_SHORT).show();
                        btnTrack.setEnabled(true);
                    });
                    return;
                }

                try {
                    JSONObject json = new JSONObject(response.body().string());
                    String title = json.getString("title");
                    String imageUrl = json.getString("imageUrl");
                    float currentPrice = Float.parseFloat(json.getString("currentPrice"));

                    float defaultNotifyPrice = currentPrice - 1f;
                    String notifyStr = notifyPriceField.getText().toString();
                    final float notifyBelowPrice;

                    if (!notifyStr.isEmpty()) {
                        float temp;
                        try {
                            temp = Float.parseFloat(notifyStr);
                        } catch (NumberFormatException e) {
                            temp = defaultNotifyPrice;
                        }
                        notifyBelowPrice = temp;
                    } else {
                        notifyBelowPrice = defaultNotifyPrice;
                    }

                    //Check if product already exists by URL
                    db.collection("products")
                            .whereEqualTo("url", productUrl)
                            .get()
                            .addOnSuccessListener(query -> {
                                if (!query.isEmpty()) {
                                    //Product exists
                                    DocumentSnapshot existing = query.getDocuments().get(0);
                                    String productId = existing.getId();
                                    addToUserTracking(productId, notifyBelowPrice);
                                } else {
                                    //Create new product
                                    createNewProduct(productUrl, title, imageUrl, currentPrice, notifyBelowPrice);
                                }
                            })
                            .addOnFailureListener(e -> requireActivity().runOnUiThread(() -> {
                                Toast.makeText(requireContext(), "Error checking product", Toast.LENGTH_SHORT).show();
                                btnTrack.setEnabled(true);
                            }));

                } catch (Exception e) {
                    e.printStackTrace();
                    requireActivity().runOnUiThread(() -> {
                        Toast.makeText(requireContext(), "Error parsing product details", Toast.LENGTH_SHORT).show();
                        btnTrack.setEnabled(true);
                    });
                }
            }
        });
    }

    private void createNewProduct(String url, String title, String imageUrl, float currentPrice, float notifyBelowPrice) {
        Product newProduct = new Product();
        newProduct.setUrl(url);
        newProduct.setTitle(title);
        newProduct.setImageUrl(imageUrl);
        newProduct.setCurrentPrice(currentPrice);

        db.collection("products")
                .add(newProduct)
                .addOnSuccessListener(docRef -> {
                    addInitialPriceHistory(docRef.getId(), currentPrice);
                    addToUserTracking(docRef.getId(), notifyBelowPrice);
                })
                .addOnFailureListener(e -> requireActivity().runOnUiThread(() -> {
                    Toast.makeText(requireContext(), "Failed to create product", Toast.LENGTH_SHORT).show();
                    btnTrack.setEnabled(true);
                }));
    }


    private void addInitialPriceHistory(String productId, float price) {
        Map<String, Object> entry = new HashMap<>();
        entry.put("price", price);
        entry.put("timestamp", new Date());

        db.collection("products")
                .document(productId)
                .collection("priceHistory")
                .add(entry);
    }

    private void addToUserTracking(String productId, float notifyBelowPrice) {
        FirebaseUser user = auth.getCurrentUser();
        if (user == null) return;

        String uid = user.getUid();
        Map<String, Object> data = new HashMap<>();
        data.put("startedTrackingAt", new Date());
        data.put("notifyBelowPrice", notifyBelowPrice);

        db.collection("users")
                .document(uid)
                .collection("trackedProducts")
                .document(productId)
                .set(data)
                .addOnSuccessListener(unused -> requireActivity().runOnUiThread(() -> {
                    Toast.makeText(requireContext(), "Product added to tracking!", Toast.LENGTH_SHORT).show();
                    btnTrack.setEnabled(true);

                    Intent intent = new Intent(requireContext(), ProductActivity.class);
                    intent.putExtra("productId", productId);
                    startActivity(intent);
                }))
                .addOnFailureListener(e -> requireActivity().runOnUiThread(() -> {
                    Toast.makeText(requireContext(), "Failed to track product", Toast.LENGTH_SHORT).show();
                    btnTrack.setEnabled(true);
                }));
    }

    public String getDomainName(String url){
        try {
            URI uri = new URI(url);
            String host = uri.getHost();

            if (host == null) return null;

            if (host.startsWith("www.")) {
                host = host.substring(4);
            }

            return host;
        } catch (URISyntaxException e) {
            e.printStackTrace();
            return null;
        }
    }

    @Override
    public void onResume() {
        super.onResume();

        MaterialToolbar activityToolbar = requireActivity().findViewById(R.id.toolbar_main);
        if (activityToolbar != null) {
            activityToolbar.setVisibility(View.GONE);
        }
    }

    @Override
    public void onPause() {
        super.onPause();

        MaterialToolbar activityToolbar = requireActivity().findViewById(R.id.toolbar_main);
        if (activityToolbar != null) {
            activityToolbar.setVisibility(View.VISIBLE);
        }
    }
}
