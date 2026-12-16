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
 * Detalle extendido de un gasto puntual con opción para compartir en texto plano.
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
            Toast.makeText(this, "Gasto no encontrado", Toast.LENGTH_SHORT).show();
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
        tvCategory.setText(expense.getCategory() + (expense.isRecurring() ? " (Recurrente)" : ""));
        tvDate.setText("Fecha: " + fullDateFormat.format(new Date(expense.getDateTimestamp())));
        tvOriginal.setText("Monto original: " + CurrencyUtils.formatAmount(
                expense.getAmountOriginal(), expense.getCurrencyCode()));
        tvConverted.setText("Monto convertido: " + CurrencyUtils.formatAmount(
                expense.getAmountConverted(), baseCurrency));

        double rateApplied = expense.getAmountOriginal() > 0
                ? expense.getAmountConverted() / expense.getAmountOriginal()
                : 1.0;
        tvRate.setText(String.format(Locale.US, "Tasa aplicada: 1 %s = %.4f %s",
                expense.getCurrencyCode(), rateApplied, baseCurrency));

        if (expense.getDescription() != null && !expense.getDescription().isEmpty()) {
            tvDescription.setText("Descripción: " + expense.getDescription());
        } else {
            tvDescription.setText("Sin descripción adicional.");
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
        String text = "Detalle de Gasto\n"
                + "Concepto: " + expense.getTitle() + "\n"
                + "Categoría: " + expense.getCategory() + "\n"
                + "Monto original: " + CurrencyUtils.formatAmount(expense.getAmountOriginal(), expense.getCurrencyCode()) + "\n"
                + "Monto en " + baseCurrency + ": " + CurrencyUtils.formatAmount(expense.getAmountConverted(), baseCurrency) + "\n"
                + String.format(Locale.US, "Tasa aplicada: 1 %s = %.4f %s\n", expense.getCurrencyCode(), rateApplied, baseCurrency)
                + "Fecha: " + fullDateFormat.format(new Date(expense.getDateTimestamp()))
                + (expense.getDescription() != null ? "\nNota: " + expense.getDescription() : "");

        Intent intent = new Intent(Intent.ACTION_SEND);
        intent.putExtra(Intent.EXTRA_SUBJECT, "Gasto: " + expense.getTitle());
        intent.putExtra(Intent.EXTRA_TEXT, text);

        if (expense.getImageUri() != null && !expense.getImageUri().isEmpty()) {
            Uri imageUri = Uri.parse(expense.getImageUri());
            intent.setType("image/*");
            intent.putExtra(Intent.EXTRA_STREAM, imageUri);
            intent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
        } else {
            intent.setType("text/plain");
        }

        startActivity(Intent.createChooser(intent, "Compartir gasto"));
    }

    private void confirmDelete() {
        new AlertDialog.Builder(this)
                .setTitle("Eliminar gasto")
                .setMessage("¿Seguro que deseas eliminar este gasto?")
                .setPositiveButton("Eliminar", (dialog, which) -> {
                    repository.deleteExpense(expense.getId());
                    Toast.makeText(this, "Gasto eliminado", Toast.LENGTH_SHORT).show();
                    finish();
                })
                .setNegativeButton("Cancelar", null)
                .show();
    }
}
