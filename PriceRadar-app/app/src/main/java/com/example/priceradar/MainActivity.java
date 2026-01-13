package com.example.priceradar;

import android.os.Bundle;
import android.view.View;

import com.google.android.material.bottomnavigation.BottomNavigationView;

import androidx.appcompat.app.AppCompatActivity;
import androidx.navigation.NavController;
import androidx.navigation.Navigation;
import androidx.navigation.ui.AppBarConfiguration;
import androidx.navigation.ui.NavigationUI;

import com.example.priceradar.databinding.ActivityMainBinding;

public class MainActivity extends AppCompatActivity {

    private ActivityMainBinding binding;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        binding = ActivityMainBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        setSupportActionBar(binding.toolbarMain);

        BottomNavigationView navView = findViewById(R.id.nav_view);

        AppBarConfiguration appBarConfiguration = new AppBarConfiguration.Builder(
                R.id.navigation_home, R.id.navigation_settings) // R.id.navigation_notifications
                .build();
        NavController navController = Navigation.findNavController(this, R.id.nav_host_fragment_activity_main);
        NavigationUI.setupActionBarWithNavController(this, navController, appBarConfiguration);
        NavigationUI.setupWithNavController(binding.navView, navController);

        navController.addOnDestinationChangedListener((controller, destination, arguments) -> {
            if (destination.getId() == R.id.navigation_settings) {
                binding.fabAdd.setVisibility(View.GONE);
            } else if (destination.getId() == R.id.navigation_find_item || destination.getId() == R.id.webViewFragment) {
                binding.fabAdd.setVisibility(View.GONE);
            } else {
                binding.fabAdd.setVisibility(View.VISIBLE);
            }

            boolean hideBottomNav = destination.getId() == R.id.navigation_find_item || destination.getId() == R.id.webViewFragment;
            binding.navView.setVisibility(hideBottomNav ? View.GONE : View.VISIBLE);
        });

        binding.fabAdd.setOnClickListener(v -> navController.navigate(R.id.navigation_find_item));
    }
}