package com.example.personalfinanceapp.ui.expense;

import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.view.View;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;

import com.bumptech.glide.Glide;
import com.example.personalfinanceapp.R;
import com.example.personalfinanceapp.data.local.FinanceRepository;
import com.example.personalfinanceapp.data.local.SessionManager;
import com.example.personalfinanceapp.data.model.Expense;
import com.example.personalfinanceapp.util.CurrencyUtils;
import com.google.android.material.appbar.MaterialToolbar;
import com.google.android.material.button.MaterialButton;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

/**
 * Detalle extendido de un gasto puntual con opción para compartir en texto plano o imagen.
 */
public class ExpenseDetailActivity extends AppCompatActivity {

    private FinanceRepository repository;
    private SessionManager sessionManager;
    private Expense expense;
    private long expenseId;
    private final SimpleDateFormat fullDateFormat =
            new SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.getDefault());

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_expense_detail);

        MaterialToolbar toolbar = findViewById(R.id.toolbarDetail);
        toolbar.setNavigationOnClickListener(v -> finish());

        repository = new FinanceRepository(this);
        sessionManager = new SessionManager(this);

        expenseId = getIntent().getLongExtra(ExpenseHistoryActivity.EXTRA_EXPENSE_ID, -1L);
        if (expenseId <= 0) {
            finish();
            return;
        }
    }

    @Override
    protected void onResume() {
        super.onResume();
        expense = repository.getExpenseById(expenseId);
        if (expense == null) {
            Toast.makeText(this, R.string.expense_detail_toast_not_found, Toast.LENGTH_SHORT).show();
            finish();
            return;
        }
        bindExpenseDetails();
    }

    private void bindExpenseDetails() {
        ImageView ivReceipt = findViewById(R.id.ivDetailReceipt);
        TextView tvTitle = findViewById(R.id.tvDetailTitle);
        TextView tvCategory = findViewById(R.id.tvDetailCategory);
        TextView tvDate = findViewById(R.id.tvDetailDate);
        TextView tvOriginal = findViewById(R.id.tvDetailOriginalAmount);
        TextView tvConverted = findViewById(R.id.tvDetailConvertedAmount);
        TextView tvRate = findViewById(R.id.tvDetailExchangeRate);
        TextView tvDescription = findViewById(R.id.tvDetailDescription);
        MaterialButton btnEdit = findViewById(R.id.btnEditExpense);
        MaterialButton btnShare = findViewById(R.id.btnShareExpense);
        MaterialButton btnDelete = findViewById(R.id.btnDeleteExpense);

        String baseCurrency = sessionManager.getBaseCurrency();

        if (expense.getImageUri() != null && !expense.getImageUri().isEmpty()) {
            ivReceipt.setVisibility(View.VISIBLE);
            Glide.with(this)
                    .load(Uri.parse(expense.getImageUri()))
                    .placeholder(android.R.drawable.ic_menu_gallery)
                    .error(android.R.drawable.ic_menu_gallery)
                    .centerCrop()
                    .into(ivReceipt);
        }

        tvTitle.setText(expense.getTitle());
        tvCategory.setText(expense.getCategory() + (expense.isRecurring() ? getString(R.string.expense_detail_recurring_suffix) : ""));
        tvDate.setText(getString(R.string.expense_detail_date, fullDateFormat.format(new Date(expense.getDateTimestamp()))));
        tvOriginal.setText(getString(R.string.expense_detail_original_amount,
                CurrencyUtils.formatAmount(expense.getAmountOriginal(), expense.getCurrencyCode())));
        tvConverted.setText(getString(R.string.expense_detail_converted_amount,
                CurrencyUtils.formatAmount(expense.getAmountConverted(), baseCurrency)));

        double rateApplied = expense.getAmountOriginal() > 0
                ? expense.getAmountConverted() / expense.getAmountOriginal()
                : 1.0;
        tvRate.setText(getString(R.string.expense_detail_exchange_rate,
                expense.getCurrencyCode(), rateApplied, baseCurrency));

        if (expense.getDescription() != null && !expense.getDescription().isEmpty()) {
            tvDescription.setText(getString(R.string.expense_detail_description, expense.getDescription()));
        } else {
            tvDescription.setText(R.string.expense_detail_no_description);
        }

        btnEdit.setOnClickListener(v -> {
            Intent intent = new Intent(ExpenseDetailActivity.this, AddExpenseActivity.class);
            intent.putExtra(AddExpenseActivity.EXTRA_EXPENSE_ID, expense.getId());
            startActivity(intent);
        });
        btnShare.setOnClickListener(v -> shareExpenseText(baseCurrency, rateApplied));
        btnDelete.setOnClickListener(v -> confirmDelete());
    }

    private void shareExpenseText(String baseCurrency, double rateApplied) {
        StringBuilder text = new StringBuilder();
        text.append(getString(R.string.expense_detail_share_title)).append("\n");
        text.append(getString(R.string.expense_detail_share_concept, expense.getTitle())).append("\n");
        text.append(getString(R.string.expense_detail_share_category, expense.getCategory())).append("\n");
        text.append(getString(R.string.expense_detail_share_original, CurrencyUtils.formatAmount(expense.getAmountOriginal(), expense.getCurrencyCode()))).append("\n");
        text.append(getString(R.string.expense_detail_share_converted, baseCurrency, CurrencyUtils.formatAmount(expense.getAmountConverted(), baseCurrency))).append("\n");
        text.append(getString(R.string.expense_detail_share_rate, expense.getCurrencyCode(), rateApplied, baseCurrency)).append("\n");
        text.append(getString(R.string.expense_detail_share_date, fullDateFormat.format(new Date(expense.getDateTimestamp()))));
        if (expense.getDescription() != null && !expense.getDescription().isEmpty()) {
            text.append("\n").append(getString(R.string.expense_detail_share_note, expense.getDescription()));
        }

        Intent intent = new Intent(Intent.ACTION_SEND);
        intent.putExtra(Intent.EXTRA_SUBJECT, getString(R.string.expense_detail_share_subject, expense.getTitle()));
        intent.putExtra(Intent.EXTRA_TEXT, text.toString());

        if (expense.getImageUri() != null && !expense.getImageUri().isEmpty()) {
            Uri imageUri = Uri.parse(expense.getImageUri());
            intent.setType("image/*");
            intent.putExtra(Intent.EXTRA_STREAM, imageUri);
            intent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
        } else {
            intent.setType("text/plain");
        }

        startActivity(Intent.createChooser(intent, getString(R.string.expense_detail_share_chooser)));
    }

    private void confirmDelete() {
        new AlertDialog.Builder(this)
                .setTitle(R.string.expense_detail_delete_dialog_title)
                .setMessage(R.string.expense_detail_delete_dialog_msg)
                .setPositiveButton(R.string.common_delete, (dialog, which) -> {
                    repository.deleteExpense(expense.getId());
                    Toast.makeText(this, R.string.expense_detail_toast_deleted, Toast.LENGTH_SHORT).show();
                    finish();
                })
                .setNegativeButton(R.string.common_cancel, null)
                .show();
    }
}
