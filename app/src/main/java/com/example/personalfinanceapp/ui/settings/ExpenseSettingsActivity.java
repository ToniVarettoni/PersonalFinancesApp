package com.example.personalfinanceapp.ui.settings;

import android.graphics.Color;
import android.os.Bundle;
import android.text.TextUtils;
import android.view.Gravity;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.BaseAdapter;
import android.widget.GridView;
import android.widget.LinearLayout;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;

import com.example.personalfinanceapp.R;
import com.example.personalfinanceapp.data.local.FinanceRepository;
import com.example.personalfinanceapp.data.local.SessionManager;
import com.example.personalfinanceapp.data.model.Category;
import com.example.personalfinanceapp.data.model.MonthlyBudget;
import com.example.personalfinanceapp.util.CurrencySpinnerAdapter;
import com.example.personalfinanceapp.util.CurrencyUtils;
import com.example.personalfinanceapp.worker.ExchangeRateSyncWorker;
import com.google.android.material.appbar.MaterialToolbar;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.textfield.TextInputEditText;

import java.util.List;

/**
 * Pantalla para editar la moneda principal, presupuesto mensual y administrar categorías con emojis,
 * con un único botón inferior "Guardar cambios".
 */
public class ExpenseSettingsActivity extends AppCompatActivity {

    private FinanceRepository repository;
    private SessionManager sessionManager;

    private Spinner spBaseCurrency;
    private TextInputEditText etBudgetAmount;
    private TextInputEditText etNewCategory;
    private LinearLayout llCategoriesList;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_expense_settings);

        repository = new FinanceRepository(this);
        sessionManager = new SessionManager(this);

        MaterialToolbar toolbar = findViewById(R.id.toolbarExpenseSettings);
        toolbar.setNavigationOnClickListener(v -> finish());

        spBaseCurrency = findViewById(R.id.spSettingsBaseCurrency);
        etBudgetAmount = findViewById(R.id.etSettingsBudgetAmount);
        etNewCategory = findViewById(R.id.etNewCategoryName);
        llCategoriesList = findViewById(R.id.llCategoriesList);

        setupCurrencySection();
        setupBudgetSection();
        setupCategoriesSection();
        setupSaveChangesButton();
    }

    private void setupCurrencySection() {
        CurrencySpinnerAdapter adapter = new CurrencySpinnerAdapter(this, CurrencyUtils.SUPPORTED_CURRENCIES);
        spBaseCurrency.setAdapter(adapter);

        int idx = CurrencyUtils.SUPPORTED_CURRENCIES.indexOf(sessionManager.getBaseCurrency());
        if (idx >= 0) {
            spBaseCurrency.setSelection(idx);
        }
    }

    private void setupBudgetSection() {
        String monthYear = FinanceRepository.getCurrentMonthYearKey();
        TextView tvBudgetTitle = findViewById(R.id.tvSettingsBudgetTitle);
        tvBudgetTitle.setText(getString(R.string.expense_settings_section_budget, monthYear));

        MonthlyBudget budget = repository.getMonthlyBudget(sessionManager.getUserId(), monthYear);
        if (budget != null && budget.getTotalAmount() > 0) {
            etBudgetAmount.setText(String.valueOf(budget.getTotalAmount()));
        }
    }

    private void setupCategoriesSection() {
        MaterialButton btnAddCategory = findViewById(R.id.btnAddCategory);
        btnAddCategory.setOnClickListener(v -> {
            String name = etNewCategory.getText() != null ? etNewCategory.getText().toString().trim() : "";
            if (TextUtils.isEmpty(name)) {
                Toast.makeText(this, R.string.expense_settings_category_empty, Toast.LENGTH_SHORT).show();
                return;
            }
            List<String> existingNames = repository.getCategoryNames(sessionManager.getUserId());
            for (String existing : existingNames) {
                if (existing.equalsIgnoreCase(name)) {
                    Toast.makeText(this, R.string.expense_settings_category_exists, Toast.LENGTH_SHORT).show();
                    return;
                }
            }
            showEmojiPickerDialog(name);
        });
        renderCategories();
    }

    private void showEmojiPickerDialog(String categoryName) {
        View dialogView = LayoutInflater.from(this).inflate(R.layout.dialog_emoji_picker, null);
        GridView gvEmojis = dialogView.findViewById(R.id.gvEmojiPicker);

        AlertDialog dialog = new AlertDialog.Builder(this)
                .setTitle(getString(R.string.expense_settings_emoji_picker_title, categoryName))
                .setView(dialogView)
                .setNegativeButton(R.string.common_cancel, null)
                .create();

        List<String> emojis = CurrencyUtils.EMOJI_CHOICES;
        gvEmojis.setAdapter(new BaseAdapter() {
            @Override
            public int getCount() {
                return emojis.size();
            }

            @Override
            public String getItem(int position) {
                return emojis.get(position);
            }

            @Override
            public long getItemId(int position) {
                return position;
            }

            @Override
            public View getView(int position, View convertView, ViewGroup parent) {
                TextView tv;
                if (convertView instanceof TextView) {
                    tv = (TextView) convertView;
                } else {
                    tv = new TextView(ExpenseSettingsActivity.this);
                    tv.setGravity(Gravity.CENTER);
                    tv.setTextSize(26);
                    tv.setPadding(8, 12, 8, 12);
                }
                tv.setText(getItem(position));
                return tv;
            }
        });

        gvEmojis.setOnItemClickListener((parent, view, position, id) -> {
            String selectedEmoji = emojis.get(position);
            long inserted = repository.addCategory(sessionManager.getUserId(), categoryName, selectedEmoji);
            if (inserted > 0) {
                etNewCategory.setText("");
                renderCategories();
                Toast.makeText(this, R.string.expense_settings_category_added, Toast.LENGTH_SHORT).show();
            } else {
                Toast.makeText(this, R.string.expense_settings_category_exists, Toast.LENGTH_SHORT).show();
            }
            dialog.dismiss();
        });

        dialog.show();
    }

    private void setupSaveChangesButton() {
        MaterialButton btnSaveChanges = findViewById(R.id.btnSaveExpenseSettingsChanges);
        btnSaveChanges.setOnClickListener(v -> saveAllChanges());
    }

    private void saveAllChanges() {
        long userId = sessionManager.getUserId();
        String monthYear = FinanceRepository.getCurrentMonthYearKey();

        // 1. Validar presupuesto si fue ingresado
        String rawBudget = etBudgetAmount.getText() != null
                ? etBudgetAmount.getText().toString().trim()
                : "";
        if (!TextUtils.isEmpty(rawBudget)) {
            double amount;
            try {
                amount = Double.parseDouble(rawBudget);
            } catch (NumberFormatException e) {
                Toast.makeText(this, R.string.budget_dialog_toast_invalid, Toast.LENGTH_SHORT).show();
                return;
            }
            if (amount <= 0) {
                Toast.makeText(this, R.string.budget_dialog_toast_must_be_positive, Toast.LENGTH_SHORT).show();
                return;
            }
            repository.saveMonthlyBudget(userId, monthYear, amount);
        }

        // 2. Actualizar moneda base si cambió
        String selectedCurrency = (String) spBaseCurrency.getSelectedItem();
        if (selectedCurrency != null && !selectedCurrency.equalsIgnoreCase(sessionManager.getBaseCurrency())) {
            repository.updateBaseCurrency(userId, selectedCurrency);
            sessionManager.setBaseCurrency(selectedCurrency);
            ExchangeRateSyncWorker.triggerImmediateSync(this);
        }

        Toast.makeText(this, R.string.expense_settings_changes_saved, Toast.LENGTH_SHORT).show();
        finish();
    }

    private void renderCategories() {
        llCategoriesList.removeAllViews();
        long userId = sessionManager.getUserId();
        List<Category> categories = repository.getCategories(userId);
        LayoutInflater inflater = LayoutInflater.from(this);

        for (final Category category : categories) {
            View row = inflater.inflate(R.layout.item_category_manage, llCategoriesList, false);
            TextView tvEmoji = row.findViewById(R.id.tvCategoryEmoji);
            View colorDot = row.findViewById(R.id.viewCategoryColor);
            TextView tvName = row.findViewById(R.id.tvCategoryName);
            MaterialButton btnDelete = row.findViewById(R.id.btnDeleteCategory);

            String emoji = category.getEmoji();
            if (emoji == null || emoji.isEmpty()) {
                emoji = CurrencyUtils.getCategoryEmoji(category.getName());
            }
            tvEmoji.setText(emoji);

            try {
                colorDot.setBackgroundColor(Color.parseColor(category.getColorHex()));
            } catch (IllegalArgumentException e) {
                colorDot.setBackgroundColor(Color.GRAY);
            }
            tvName.setText(category.getName());

            btnDelete.setOnClickListener(v -> {
                if (categories.size() <= 1) {
                    Toast.makeText(this, R.string.expense_settings_category_last_warning, Toast.LENGTH_SHORT).show();
                    return;
                }
                repository.deleteCategory(category.getId());
                renderCategories();
            });

            llCategoriesList.addView(row);
        }
    }
}
