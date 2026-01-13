package com.example.priceradar.ui.home;

import android.content.Intent;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;
import androidx.recyclerview.widget.LinearLayoutManager;

import com.example.priceradar.Product;
import com.example.priceradar.ProductActivity;
import com.example.priceradar.ProductAdapter;
import com.example.priceradar.databinding.FragmentHomeBinding;

import java.util.ArrayList;

public class HomeFragment extends Fragment {
    private FragmentHomeBinding binding;
    private ProductAdapter adapter;
    private HomeViewModel homeViewModel;

    public View onCreateView(@NonNull LayoutInflater inflater, ViewGroup container, Bundle savedInstanceState) {
        homeViewModel = new ViewModelProvider(this).get(HomeViewModel.class);
        binding = FragmentHomeBinding.inflate(inflater, container, false);
        View root = binding.getRoot();

        adapter = new ProductAdapter(new ArrayList<>(), product -> {
            Intent intent = new Intent(getContext(), ProductActivity.class);
            intent.putExtra("productId", product.getId());
            startActivity(intent);
        });

        binding.recyclerView.setLayoutManager(new LinearLayoutManager(getContext()));
        binding.recyclerView.setAdapter(adapter);

        homeViewModel.getProducts().observe(getViewLifecycleOwner(), products -> {
            adapter.updateList(products);
            binding.emptyStateText.setVisibility(products.isEmpty() ? View.VISIBLE : View.GONE);
        });

        homeViewModel.fetchProducts();

        return root;
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}