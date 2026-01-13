package com.example.priceradar;

import android.graphics.Color;
import android.os.Bundle;

import androidx.activity.OnBackPressedCallback;
import androidx.fragment.app.Fragment;
import androidx.navigation.Navigation;
import androidx.navigation.fragment.NavHostFragment;

import android.text.TextUtils;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.widget.Button;
import android.widget.EditText;
import android.widget.Toast;

import com.google.android.material.appbar.MaterialToolbar;

public class FindProdFragment extends Fragment {
    private EditText editText;
    private Button btnFind;

    public FindProdFragment() {}

    @Override
    public View onCreateView(LayoutInflater inflater, ViewGroup container, Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_find_prod, container, false);

        editText = view.findViewById(R.id.edit_text);
        btnFind = view.findViewById(R.id.btn_find);
        MaterialToolbar toolbar = view.findViewById(R.id.fragment_toolbar);

        requireActivity().getOnBackPressedDispatcher().addCallback(getViewLifecycleOwner(), new OnBackPressedCallback(true) {
            @Override
            public void handleOnBackPressed() {
                NavHostFragment.findNavController(FindProdFragment.this).popBackStack();
            }
        });

        toolbar.setNavigationOnClickListener(v -> NavHostFragment.findNavController(this).popBackStack());

        toolbar.setOnMenuItemClickListener(item -> {
            if (item.getItemId() == R.id.action_close) {
                NavHostFragment.findNavController(this).popBackStack();
                return true;
            }
            return false;
        });

        btnFind.setOnClickListener(v -> {
            String url = editText.getText().toString().trim();
            if (!TextUtils.isEmpty(url)) { //&& Patterns.WEB_URL.matcher(url).matches()
                if (!url.startsWith("http://") && !url.startsWith("https://")) {
                    url = "https://" + url;
                }

                Bundle bundle = new Bundle();
                bundle.putString("url", url);

                Navigation.findNavController(v).navigate(R.id.action_findFragment_to_webViewFragment, bundle);
            }  else Toast.makeText(getActivity(),"Please enter a URL",Toast.LENGTH_SHORT).show();
        });

        //else if (!Patterns.WEB_URL.matcher(url).matches()) {
        //                Toast.makeText(getActivity(), "Invalid URL", Toast.LENGTH_SHORT).show();
        //            }

        return view;
    }

    @Override
    public void onResume() {
        super.onResume();

        MaterialToolbar activityToolbar = requireActivity().findViewById(R.id.toolbar_main);
        if (activityToolbar != null) {
            activityToolbar.setVisibility(View.GONE);
        }

        Window window = requireActivity().getWindow();
        window.setStatusBarColor(Color.parseColor("#221451"));
    }

    @Override
    public void onPause() {
        super.onPause();

        MaterialToolbar activityToolbar = requireActivity().findViewById(R.id.toolbar_main);
        if (activityToolbar != null) {
            activityToolbar.setVisibility(View.VISIBLE);
        }

        Window window = requireActivity().getWindow();
        window.setStatusBarColor(Color.TRANSPARENT);
    }
}