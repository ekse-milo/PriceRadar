package com.example.priceradar.ui.home;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.ViewModel;

import com.example.priceradar.Product;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FieldPath;
import com.google.firebase.firestore.FirebaseFirestore;

import java.util.ArrayList;
import java.util.List;

public class HomeViewModel extends ViewModel {

    private final MutableLiveData<List<Product>> products = new MutableLiveData<>();
    private final FirebaseFirestore db = FirebaseFirestore.getInstance();
    private final FirebaseAuth auth = FirebaseAuth.getInstance();

    public LiveData<List<Product>> getProducts() {
        return products;
    }

    public void fetchProducts() {
        FirebaseUser user = auth.getCurrentUser();
        if (user == null) return; //user not logged in

        String uid = user.getUid();

        db.collection("users")
                .document(uid)
                .collection("trackedProducts")
                .addSnapshotListener((trackedSnapshots, e) -> {
                    if (e != null || trackedSnapshots == null) return;

                    List<String> productIds = new ArrayList<>();
                    for (DocumentSnapshot doc : trackedSnapshots.getDocuments()) {
                        productIds.add(doc.getId()); //trackedProducts docId = productId
                    }

                    if (productIds.isEmpty()) {
                        products.setValue(new ArrayList<>());
                        return;
                    }

                    db.collection("products")
                            .whereIn(FieldPath.documentId(), productIds)
                            .addSnapshotListener((productSnapshots, e2) -> {
                                if (e2 != null || productSnapshots == null) return;

                                List<Product> productList = new ArrayList<>();
                                for (DocumentSnapshot doc : productSnapshots.getDocuments()) {
                                    Product product = doc.toObject(Product.class);
                                    if (product != null) {
                                        product.setId(doc.getId());
                                        productList.add(product);
                                    }
                                }

                                products.setValue(productList);
                            });
                });
    }
}