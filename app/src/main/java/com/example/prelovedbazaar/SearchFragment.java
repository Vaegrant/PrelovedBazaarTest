package com.example.prelovedbazaar;

import android.app.AlertDialog;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;

import com.example.prelovedbazaar.adapter.ItemListingAdapter;
import com.example.prelovedbazaar.databinding.FragmentSearchBinding;
import com.example.prelovedbazaar.model.ItemListing;
import com.example.prelovedbazaar.repository.FirebaseRepository;
import com.google.android.material.chip.Chip;

import java.util.ArrayList;
import java.util.List;

public class SearchFragment extends Fragment implements ItemListingAdapter.OnItemActionListener {

    private FragmentSearchBinding binding;
    private ItemListingAdapter adapter;
    private String selectedCategory = "All";
    private String searchQuery = "";

    public SearchFragment() {
        // Required empty public constructor
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        binding = FragmentSearchBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        setupRecyclerView();
        setupSearchAndCategoryFilters();
        setupFab();
        loadListings();
    }

    private void setupRecyclerView() {
        adapter = new ItemListingAdapter(this);
        binding.rvListings.setLayoutManager(new LinearLayoutManager(getContext()));
        binding.rvListings.setAdapter(adapter);
    }

    private void setupSearchAndCategoryFilters() {
        binding.etSearch.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {}

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                searchQuery = s != null ? s.toString() : "";
                adapter.filter(searchQuery, selectedCategory);
                checkEmptyState();
            }

            @Override
            public void afterTextChanged(Editable s) {}
        });

        binding.chipGroupCategory.setOnCheckedStateChangeListener((group, checkedIds) -> {
            if (checkedIds.isEmpty()) {
                selectedCategory = "All";
            } else {
                int chipId = checkedIds.get(0);
                Chip chip = group.findViewById(chipId);
                selectedCategory = chip != null ? chip.getText().toString() : "All";
            }
            adapter.filter(searchQuery, selectedCategory);
            checkEmptyState();
        });
    }

    private void setupFab() {
        binding.fabAddListing.setOnClickListener(v -> {
            AddEditListingDialogFragment dialog = AddEditListingDialogFragment.newInstance(null);
            dialog.setOnListingSavedListener(this::loadListings);
            dialog.show(getParentFragmentManager(), "AddListingDialog");
        });
    }

    public void loadListings() {
        binding.progressBar.setVisibility(View.VISIBLE);
        FirebaseRepository.getInstance().getItems(new FirebaseRepository.Callback<List<ItemListing>>() {
            @Override
            public void onSuccess(List<ItemListing> result) {
                if (getContext() == null || binding == null) return;
                binding.progressBar.setVisibility(View.GONE);
                adapter.setItems(result);
                adapter.filter(searchQuery, selectedCategory);
                checkEmptyState();
            }

            @Override
            public void onError(String errorMessage) {
                if (getContext() == null || binding == null) return;
                binding.progressBar.setVisibility(View.GONE);
                Toast.makeText(getContext(), "Error: " + errorMessage, Toast.LENGTH_SHORT).show();
            }
        });
    }

    private void checkEmptyState() {
        if (binding == null) return;
        if (adapter.getItemCount() == 0) {
            binding.tvEmptyState.setVisibility(View.VISIBLE);
        } else {
            binding.tvEmptyState.setVisibility(View.GONE);
        }
    }

    @Override
    public void onEdit(ItemListing item) {
        AddEditListingDialogFragment dialog = AddEditListingDialogFragment.newInstance(item);
        dialog.setOnListingSavedListener(this::loadListings);
        dialog.show(getParentFragmentManager(), "EditListingDialog");
    }

    @Override
    public void onDelete(ItemListing item) {
        new AlertDialog.Builder(requireContext())
                .setTitle("Delete Listing")
                .setMessage("Are you sure you want to delete '" + item.getTitle() + "'?")
                .setPositiveButton("Delete", (dialog, which) -> {
                    FirebaseRepository.getInstance().deleteItem(item.getId(), new FirebaseRepository.Callback<Void>() {
                        @Override
                        public void onSuccess(Void result) {
                            Toast.makeText(getContext(), "Listing deleted", Toast.LENGTH_SHORT).show();
                            loadListings();
                        }

                        @Override
                        public void onError(String errorMessage) {
                            Toast.makeText(getContext(), "Failed to delete: " + errorMessage, Toast.LENGTH_SHORT).show();
                        }
                    });
                })
                .setNegativeButton("Cancel", null)
                .show();
    }

    @Override
    public void onBuy(ItemListing item) {
        CheckoutDialogFragment checkoutDialog = CheckoutDialogFragment.newInstance(item);
        checkoutDialog.setOnCheckoutCompletedListener(this::loadListings);
        checkoutDialog.show(getParentFragmentManager(), "CheckoutDialog");
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
