package com.example.prelovedbazaar.repository;

import android.util.Log;

import com.example.prelovedbazaar.model.ItemListing;
import com.example.prelovedbazaar.model.OrderItem;
import com.google.firebase.firestore.CollectionReference;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.Query;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

public class FirebaseRepository {
    private static final String TAG = "FirebaseRepository";
    private static final String COLLECTION_ITEMS = "items";
    private static final String COLLECTION_ORDERS = "orders";

    private static FirebaseRepository instance;
    private CollectionReference itemsRef;
    private CollectionReference ordersRef;

    // Fallback in-memory list for instant testing/offline support
    private final List<ItemListing> mockItems = new ArrayList<>();

    public interface Callback<T> {
        void onSuccess(T result);
        void onError(String errorMessage);
    }

    private FirebaseRepository() {
        try {
            FirebaseFirestore db = FirebaseFirestore.getInstance();
            itemsRef = db.collection(COLLECTION_ITEMS);
            ordersRef = db.collection(COLLECTION_ORDERS);
        } catch (Exception e) {
            Log.e(TAG, "Firestore initialization error: " + e.getMessage());
        }
        initSampleItems();
    }

    public static synchronized FirebaseRepository getInstance() {
        if (instance == null) {
            instance = new FirebaseRepository();
        }
        return instance;
    }

    private void initSampleItems() {
        mockItems.add(new ItemListing(
                "item-1",
                "CSC587 Mobile Programming Textbook",
                "Excellent condition textbook with no highlighting. Perfect for semester students.",
                45.00,
                "Textbooks",
                "user-101",
                "Syamil Haziq",
                "",
                "AVAILABLE",
                System.currentTimeMillis() - 86400000
        ));
        mockItems.add(new ItemListing(
                "item-2",
                "Logitech Wireless Mouse",
                "Used for 2 months, quiet click ergonomics, works like new.",
                25.00,
                "Electronics",
                "user-102",
                "Umar Faruq",
                "",
                "AVAILABLE",
                System.currentTimeMillis() - 43200000
        ));
        mockItems.add(new ItemListing(
                "item-3",
                "UiTM Denim Jacket (Size M)",
                "Preloved oversized denim jacket, super clean and comfy.",
                35.00,
                "Clothing",
                "user-103",
                "Arieanna Jayne",
                "",
                "AVAILABLE",
                System.currentTimeMillis() - 21600000
        ));
    }

    // CREATE
    public void createItem(ItemListing item, Callback<String> callback) {
        if (item.getId() == null || item.getId().trim().isEmpty()) {
            item.setId(UUID.randomUUID().toString());
        }
        item.setCreatedAt(System.currentTimeMillis());
        item.setStatus("AVAILABLE");

        // Save locally first
        mockItems.add(0, item);

        if (itemsRef != null) {
            itemsRef.document(item.getId())
                    .set(item)
                    .addOnSuccessListener(aVoid -> Log.d(TAG, "Item synced to Firestore: " + item.getId()))
                    .addOnFailureListener(e -> Log.w(TAG, "Firestore create offline queued", e));
        }

        if (callback != null) callback.onSuccess(item.getId());
    }

    // READ
    public void getItems(Callback<List<ItemListing>> callback) {
        // Immediately return local/cached items so UI renders instantly
        if (callback != null) {
            callback.onSuccess(new ArrayList<>(mockItems));
        }

        // Listen for live Firestore updates in background
        if (itemsRef != null) {
            itemsRef.orderBy("createdAt", Query.Direction.DESCENDING)
                    .addSnapshotListener((queryDocumentSnapshots, e) -> {
                        if (e != null) {
                            Log.w(TAG, "Firestore listen failed", e);
                            return;
                        }

                        if (queryDocumentSnapshots != null && !queryDocumentSnapshots.isEmpty()) {
                            List<ItemListing> items = new ArrayList<>();
                            for (DocumentSnapshot doc : queryDocumentSnapshots.getDocuments()) {
                                ItemListing item = doc.toObject(ItemListing.class);
                                if (item != null) {
                                    items.add(item);
                                }
                            }
                            mockItems.clear();
                            mockItems.addAll(items);
                            if (callback != null) callback.onSuccess(new ArrayList<>(mockItems));
                        }
                    });
        }
    }

    // UPDATE
    public void updateItem(ItemListing item, Callback<Void> callback) {
        for (int i = 0; i < mockItems.size(); i++) {
            if (mockItems.get(i).getId().equals(item.getId())) {
                mockItems.set(i, item);
                break;
            }
        }

        if (itemsRef != null) {
            itemsRef.document(item.getId())
                    .set(item)
                    .addOnSuccessListener(aVoid -> Log.d(TAG, "Item updated in Firestore: " + item.getId()))
                    .addOnFailureListener(e -> Log.w(TAG, "Firestore update offline queued", e));
        }

        if (callback != null) callback.onSuccess(null);
    }

    // DELETE
    public void deleteItem(String id, Callback<Void> callback) {
        mockItems.removeIf(item -> item.getId().equals(id));

        if (itemsRef != null) {
            itemsRef.document(id)
                    .delete()
                    .addOnSuccessListener(aVoid -> Log.d(TAG, "Item deleted in Firestore: " + id))
                    .addOnFailureListener(e -> Log.w(TAG, "Firestore delete offline queued", e));
        }

        if (callback != null) callback.onSuccess(null);
    }

    // FAKE CHECKOUT / ORDER PLACEMENT
    public void processCheckout(OrderItem order, Callback<Void> callback) {
        if (order.getOrderId() == null || order.getOrderId().trim().isEmpty()) {
            order.setOrderId("ORD-" + System.currentTimeMillis());
        }
        order.setTimestamp(System.currentTimeMillis());
        order.setStatus("PAID");

        for (ItemListing item : mockItems) {
            if (item.getId().equals(order.getItemId())) {
                item.setStatus("SOLD");
                updateItem(item, null);
                break;
            }
        }

        if (ordersRef != null) {
            ordersRef.document(order.getOrderId())
                    .set(order)
                    .addOnSuccessListener(aVoid -> Log.d(TAG, "Checkout order synced to Firestore: " + order.getOrderId()))
                    .addOnFailureListener(e -> Log.w(TAG, "Firestore order save offline queued", e));
        }

        if (callback != null) callback.onSuccess(null);
    }
}
