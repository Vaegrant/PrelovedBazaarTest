package com.example.prelovedbazaar.adapter;

import android.content.Context;
import android.graphics.Color;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.example.prelovedbazaar.databinding.ItemListingCardBinding;
import com.example.prelovedbazaar.model.ItemListing;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class ItemListingAdapter extends RecyclerView.Adapter<ItemListingAdapter.ViewHolder> {

    public interface OnItemActionListener {
        void onEdit(ItemListing item);
        void onDelete(ItemListing item);
        void onBuy(ItemListing item);
    }

    private List<ItemListing> itemList = new ArrayList<>();
    private List<ItemListing> filteredList = new ArrayList<>();
    private final OnItemActionListener listener;

    public ItemListingAdapter(OnItemActionListener listener) {
        this.listener = listener;
    }

    public void setItems(List<ItemListing> items) {
        this.itemList = new ArrayList<>(items);
        this.filteredList = new ArrayList<>(items);
        notifyDataSetChanged();
    }

    public void filter(String query, String categoryFilter) {
        filteredList.clear();
        String q = query == null ? "" : query.toLowerCase(Locale.ROOT).trim();
        for (ItemListing item : itemList) {
            boolean matchesQuery = q.isEmpty() ||
                    item.getTitle().toLowerCase(Locale.ROOT).contains(q) ||
                    item.getDescription().toLowerCase(Locale.ROOT).contains(q) ||
                    item.getCategory().toLowerCase(Locale.ROOT).contains(q);

            boolean matchesCategory = categoryFilter == null || categoryFilter.equals("All") ||
                    item.getCategory().equalsIgnoreCase(categoryFilter);

            if (matchesQuery && matchesCategory) {
                filteredList.add(item);
            }
        }
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        ItemListingCardBinding binding = ItemListingCardBinding.inflate(
                LayoutInflater.from(parent.getContext()), parent, false);
        return new ViewHolder(binding);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        ItemListing item = filteredList.get(position);
        holder.bind(item);
    }

    @Override
    public int getItemCount() {
        return filteredList.size();
    }

    class ViewHolder extends RecyclerView.ViewHolder {
        private final ItemListingCardBinding binding;

        ViewHolder(ItemListingCardBinding binding) {
            super(binding.getRoot());
            this.binding = binding;
        }

        void bind(ItemListing item) {
            binding.tvTitle.setText(item.getTitle());
            binding.tvDescription.setText(item.getDescription());
            binding.tvPrice.setText(String.format(Locale.getDefault(), "RM %.2f", item.getPrice()));
            binding.tvCategory.setText(item.getCategory());
            binding.tvSeller.setText("Seller: " + (item.getSellerName() != null ? item.getSellerName() : "Anonymous"));

            if ("SOLD".equalsIgnoreCase(item.getStatus())) {
                binding.tvStatus.setText("SOLD");
                binding.tvStatus.setTextColor(Color.parseColor("#D32F2F"));
                binding.btnBuy.setEnabled(false);
                binding.btnBuy.setText("Sold");
                binding.btnBuy.setAlpha(0.6f);
            } else {
                binding.tvStatus.setText("AVAILABLE");
                binding.tvStatus.setTextColor(Color.parseColor("#2E7D32"));
                binding.btnBuy.setEnabled(true);
                binding.btnBuy.setText("Buy Now");
                binding.btnBuy.setAlpha(1.0f);
            }

            binding.btnEdit.setOnClickListener(v -> {
                if (listener != null) listener.onEdit(item);
            });

            binding.btnDelete.setOnClickListener(v -> {
                if (listener != null) listener.onDelete(item);
            });

            binding.btnBuy.setOnClickListener(v -> {
                if (listener != null) listener.onBuy(item);
            });
        }
    }
}
