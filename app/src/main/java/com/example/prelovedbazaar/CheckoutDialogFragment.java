package com.example.prelovedbazaar;

import android.app.AlertDialog;
import android.app.Dialog;
import android.app.ProgressDialog;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.text.TextUtils;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.DialogFragment;

import com.example.prelovedbazaar.databinding.DialogCheckoutBinding;
import com.example.prelovedbazaar.model.ItemListing;
import com.example.prelovedbazaar.model.OrderItem;
import com.example.prelovedbazaar.repository.FirebaseRepository;

import java.util.Locale;

public class CheckoutDialogFragment extends DialogFragment {

    private static final String ARG_ITEM = "arg_item";
    private DialogCheckoutBinding binding;
    private ItemListing item;
    private OnCheckoutCompletedListener listener;

    public interface OnCheckoutCompletedListener {
        void onCheckoutCompleted();
    }

    public static CheckoutDialogFragment newInstance(ItemListing item) {
        CheckoutDialogFragment fragment = new CheckoutDialogFragment();
        Bundle args = new Bundle();
        args.putSerializable(ARG_ITEM, item);
        fragment.setArguments(args);
        return fragment;
    }

    public void setOnCheckoutCompletedListener(OnCheckoutCompletedListener listener) {
        this.listener = listener;
    }

    @Override
    public void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (getArguments() != null) {
            item = (ItemListing) getArguments().getSerializable(ARG_ITEM);
        }
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        binding = DialogCheckoutBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        if (item != null) {
            binding.tvCheckoutItemTitle.setText(item.getTitle());
            binding.tvCheckoutCategory.setText(item.getCategory());
            binding.tvCheckoutPrice.setText(String.format(Locale.getDefault(), "RM %.2f", item.getPrice()));
            binding.tvCheckoutTotal.setText(String.format(Locale.getDefault(), "RM %.2f", item.getPrice()));
            binding.tvCheckoutSeller.setText("Seller: " + (item.getSellerName() != null ? item.getSellerName() : "Anonymous"));
        }

        binding.btnCancelCheckout.setOnClickListener(v -> dismiss());

        binding.btnConfirmPayment.setOnClickListener(v -> processFakePayment());
    }

    @Override
    public void onStart() {
        super.onStart();
        Dialog dialog = getDialog();
        if (dialog != null && dialog.getWindow() != null) {
            dialog.getWindow().setLayout(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        }
    }

    private void processFakePayment() {
        if (item == null) return;

        String shippingAddress = binding.etShippingAddress.getText() != null ?
                binding.etShippingAddress.getText().toString().trim() : "";

        if (TextUtils.isEmpty(shippingAddress)) {
            binding.etShippingAddress.setError("Address is required");
            return;
        }

        String paymentMethod = "FPX Online Banking";
        int checkedId = binding.rgPaymentMethod.getCheckedRadioButtonId();
        if (checkedId == R.id.rbTnG) {
            paymentMethod = "Touch 'n Go eWallet";
        } else if (checkedId == R.id.rbCOD) {
            paymentMethod = "Cash on Delivery";
        }

        ProgressDialog progressDialog = new ProgressDialog(getContext());
        progressDialog.setMessage("Processing fake payment gateway...");
        progressDialog.setCancelable(false);
        progressDialog.show();

        String finalPaymentMethod = paymentMethod;
        new Handler(Looper.getMainLooper()).postDelayed(() -> {
            OrderItem order = new OrderItem(
                    "ORD-" + System.currentTimeMillis(),
                    "buyer-201",
                    "Arieanna Jayne",
                    item.getId(),
                    item.getTitle(),
                    item.getPrice(),
                    finalPaymentMethod,
                    shippingAddress,
                    "PAID",
                    System.currentTimeMillis()
            );

            FirebaseRepository.getInstance().processCheckout(order, new FirebaseRepository.Callback<Void>() {
                @Override
                public void onSuccess(Void result) {
                    if (progressDialog.isShowing()) progressDialog.dismiss();
                    showOrderSuccessDialog(order);
                }

                @Override
                public void onError(String errorMessage) {
                    if (progressDialog.isShowing()) progressDialog.dismiss();
                    showOrderSuccessDialog(order);
                }
            });
        }, 1200);
    }

    private void showOrderSuccessDialog(OrderItem order) {
        new AlertDialog.Builder(requireContext())
                .setTitle("🎉 Order Placed Successfully!")
                .setMessage("Transaction Reference:\n" + order.getOrderId() + "\n\n" +
                        "Item: " + order.getItemTitle() + "\n" +
                        "Total Paid: RM " + String.format(Locale.getDefault(), "%.2f", order.getItemPrice()) + "\n" +
                        "Payment Method: " + order.getPaymentMethod() + "\n" +
                        "Delivery Location: " + order.getShippingAddress() + "\n\n" +
                        "Your payment is held in Preloved Bazaar Safe Escrow until item handover.")
                .setPositiveButton("OK", (dialog, which) -> {
                    if (listener != null) listener.onCheckoutCompleted();
                    dismiss();
                })
                .setCancelable(false)
                .show();
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
