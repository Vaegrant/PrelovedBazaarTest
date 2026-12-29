package com.example.prelovedbazaar;

import android.app.Dialog;
import android.os.Bundle;
import android.text.TextUtils;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ArrayAdapter;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.DialogFragment;

import com.example.prelovedbazaar.databinding.DialogAddEditListingBinding;
import com.example.prelovedbazaar.model.ItemListing;
import com.example.prelovedbazaar.repository.FirebaseRepository;

public class AddEditListingDialogFragment extends DialogFragment {

    private static final String ARG_ITEM = "arg_item";
    private DialogAddEditListingBinding binding;
    private ItemListing itemToEdit;
    private OnListingSavedListener listener;

    public interface OnListingSavedListener {
        void onSaved();
    }

    public static AddEditListingDialogFragment newInstance(@Nullable ItemListing item) {
        AddEditListingDialogFragment fragment = new AddEditListingDialogFragment();
        Bundle args = new Bundle();
        if (item != null) {
            args.putSerializable(ARG_ITEM, item);
        }
        fragment.setArguments(args);
        return fragment;
    }

    public void setOnListingSavedListener(OnListingSavedListener listener) {
        this.listener = listener;
    }

    @Override
    public void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (getArguments() != null) {
            itemToEdit = (ItemListing) getArguments().getSerializable(ARG_ITEM);
        }
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        binding = DialogAddEditListingBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        String[] categories = new String[]{"Textbooks", "Electronics", "Clothing", "Others"};
        ArrayAdapter<String> categoryAdapter = new ArrayAdapter<>(requireContext(),
                android.R.layout.simple_dropdown_item_1line, categories);
        binding.actvCategory.setAdapter(categoryAdapter);

        if (itemToEdit != null) {
            binding.tvDialogTitle.setText("Edit Item Listing");
            binding.etTitle.setText(itemToEdit.getTitle());
            binding.etPrice.setText(String.valueOf(itemToEdit.getPrice()));
            binding.actvCategory.setText(itemToEdit.getCategory(), false);
            binding.etSellerName.setText(itemToEdit.getSellerName());
            binding.etDescription.setText(itemToEdit.getDescription());
        } else {
            binding.tvDialogTitle.setText("Add Item Listing");
            binding.etSellerName.setText("Umar Faruq");
            binding.actvCategory.setText("Textbooks", false);
        }

        binding.btnCancel.setOnClickListener(v -> dismiss());

        binding.btnSave.setOnClickListener(v -> saveListing());
    }

    @Override
    public void onStart() {
        super.onStart();
        Dialog dialog = getDialog();
        if (dialog != null && dialog.getWindow() != null) {
            dialog.getWindow().setLayout(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        }
    }

    private void saveListing() {
        String title = binding.etTitle.getText() != null ? binding.etTitle.getText().toString().trim() : "";
        String priceStr = binding.etPrice.getText() != null ? binding.etPrice.getText().toString().trim() : "";
        String category = binding.actvCategory.getText() != null ? binding.actvCategory.getText().toString().trim() : "Others";
        String sellerName = binding.etSellerName.getText() != null ? binding.etSellerName.getText().toString().trim() : "Anonymous";
        String description = binding.etDescription.getText() != null ? binding.etDescription.getText().toString().trim() : "";

        if (TextUtils.isEmpty(title)) {
            binding.etTitle.setError("Title is required");
            return;
        }

        if (TextUtils.isEmpty(priceStr)) {
            binding.etPrice.setError("Price is required");
            return;
        }

        double price;
        try {
            price = Double.parseDouble(priceStr);
        } catch (NumberFormatException e) {
            binding.etPrice.setError("Invalid price");
            return;
        }

        if (itemToEdit == null) {
            ItemListing newItem = new ItemListing(
                    null,
                    title,
                    description,
                    price,
                    category,
                    "user-" + System.currentTimeMillis() % 1000,
                    sellerName,
                    "",
                    "AVAILABLE",
                    System.currentTimeMillis()
            );

            FirebaseRepository.getInstance().createItem(newItem, new FirebaseRepository.Callback<String>() {
                @Override
                public void onSuccess(String result) {
                    Toast.makeText(getContext(), "Item listed successfully!", Toast.LENGTH_SHORT).show();
                    if (listener != null) listener.onSaved();
                    dismiss();
                }

                @Override
                public void onError(String errorMessage) {
                    Toast.makeText(getContext(), "Error: " + errorMessage, Toast.LENGTH_SHORT).show();
                }
            });
        } else {
            itemToEdit.setTitle(title);
            itemToEdit.setPrice(price);
            itemToEdit.setCategory(category);
            itemToEdit.setSellerName(sellerName);
            itemToEdit.setDescription(description);

            FirebaseRepository.getInstance().updateItem(itemToEdit, new FirebaseRepository.Callback<Void>() {
                @Override
                public void onSuccess(Void result) {
                    Toast.makeText(getContext(), "Item updated successfully!", Toast.LENGTH_SHORT).show();
                    if (listener != null) listener.onSaved();
                    dismiss();
                }

                @Override
                public void onError(String errorMessage) {
                    Toast.makeText(getContext(), "Error: " + errorMessage, Toast.LENGTH_SHORT).show();
                }
            });
        }
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
