package com.example.prelovedbazaar;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;

import com.example.prelovedbazaar.adapter.ItemListingAdapter;
import com.example.prelovedbazaar.databinding.FragmentCartBinding;
import com.example.prelovedbazaar.model.ItemListing;
import com.example.prelovedbazaar.repository.FirebaseRepository;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class CartFragment extends Fragment implements ItemListingAdapter.OnItemActionListener {

    private FragmentCartBinding binding;
    private ItemListingAdapter adapter;
    private List<ItemListing> cartList = new ArrayList<>();

    public CartFragment() {
        // Required empty public constructor
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        binding = FragmentCartBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        adapter = new ItemListingAdapter(this);
        binding.rvCartItems.setLayoutManager(new LinearLayoutManager(getContext()));
        binding.rvCartItems.setAdapter(adapter);

        loadCartItems();

        binding.btnCartCheckout.setOnClickListener(v -> {
            if (cartList.isEmpty()) {
                Toast.makeText(getContext(), "Your cart is empty!", Toast.LENGTH_SHORT).show();
                return;
            }
            ItemListing topItem = cartList.get(0);
            CheckoutDialogFragment checkoutDialog = CheckoutDialogFragment.newInstance(topItem);
            checkoutDialog.setOnCheckoutCompletedListener(this::loadCartItems);
            checkoutDialog.show(getParentFragmentManager(), "CartCheckoutDialog");
        });
    }

    private void loadCartItems() {
        FirebaseRepository.getInstance().getItems(new FirebaseRepository.Callback<List<ItemListing>>() {
            @Override
            public void onSuccess(List<ItemListing> result) {
                if (getContext() == null || binding == null) return;
                cartList.clear();
                double total = 0;
                for (ItemListing item : result) {
                    if ("AVAILABLE".equalsIgnoreCase(item.getStatus())) {
                        cartList.add(item);
                        total += item.getPrice();
                    }
                }
                adapter.setItems(cartList);
                binding.tvCartTotal.setText(String.format(Locale.getDefault(), "RM %.2f", total));

                if (cartList.isEmpty()) {
                    binding.tvEmptyCart.setVisibility(View.VISIBLE);
                    binding.btnCartCheckout.setEnabled(false);
                } else {
                    binding.tvEmptyCart.setVisibility(View.GONE);
                    binding.btnCartCheckout.setEnabled(true);
                }
            }

            @Override
            public void onError(String errorMessage) {
                if (getContext() == null || binding == null) return;
                Toast.makeText(getContext(), "Error loading cart: " + errorMessage, Toast.LENGTH_SHORT).show();
            }
        });
    }

    @Override
    public void onEdit(ItemListing item) {
        AddEditListingDialogFragment dialog = AddEditListingDialogFragment.newInstance(item);
        dialog.setOnListingSavedListener(this::loadCartItems);
        dialog.show(getParentFragmentManager(), "EditCartItemDialog");
    }

    @Override
    public void onDelete(ItemListing item) {
        FirebaseRepository.getInstance().deleteItem(item.getId(), new FirebaseRepository.Callback<Void>() {
            @Override
            public void onSuccess(Void result) {
                Toast.makeText(getContext(), "Item removed from cart", Toast.LENGTH_SHORT).show();
                loadCartItems();
            }

            @Override
            public void onError(String errorMessage) {
                Toast.makeText(getContext(), "Error: " + errorMessage, Toast.LENGTH_SHORT).show();
            }
        });
    }

    @Override
    public void onBuy(ItemListing item) {
        CheckoutDialogFragment checkoutDialog = CheckoutDialogFragment.newInstance(item);
        checkoutDialog.setOnCheckoutCompletedListener(this::loadCartItems);
        checkoutDialog.show(getParentFragmentManager(), "DirectBuyDialog");
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
