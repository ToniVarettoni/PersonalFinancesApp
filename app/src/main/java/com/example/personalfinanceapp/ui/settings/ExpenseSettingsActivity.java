package com.example.personalfinanceapp.ui.settings;

import android.graphics.Color;
import android.os.Bundle;
import android.text.TextUtils;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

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
 * Pantalla para editar la moneda principal, presupuesto mensual y administrar categorías.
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
    }

    private void setupCurrencySection() {
        CurrencySpinnerAdapter adapter = new CurrencySpinnerAdapter(this, CurrencyUtils.SUPPORTED_CURRENCIES);
        spBaseCurrency.setAdapter(adapter);

        int idx = CurrencyUtils.SUPPORTED_CURRENCIES.indexOf(sessionManager.getBaseCurrency());
        if (idx >= 0) {
            spBaseCurrency.setSelection(idx);
        }

        MaterialButton btnSaveCurrency = findViewById(R.id.btnSaveBaseCurrency);
        btnSaveCurrency.setOnClickListener(v -> {
            String selected = (String) spBaseCurrency.getSelectedItem();
            if (selected == null) {
                return;
            }
            repository.updateBaseCurrency(sessionManager.getUserId(), selected);
            sessionManager.setBaseCurrency(selected);
            ExchangeRateSyncWorker.triggerImmediateSync(this);
            Toast.makeText(this, R.string.expense_settings_currency_saved, Toast.LENGTH_SHORT).show();
        });
    }

    private void setupBudgetSection() {
        String monthYear = FinanceRepository.getCurrentMonthYearKey();
        TextView tvBudgetTitle = findViewById(R.id.tvSettingsBudgetTitle);
        tvBudgetTitle.setText(getString(R.string.expense_settings_section_budget, monthYear));

        MonthlyBudget budget = repository.getMonthlyBudget(sessionManager.getUserId(), monthYear);
        if (budget != null && budget.getTotalAmount() > 0) {
            etBudgetAmount.setText(String.valueOf(budget.getTotalAmount()));
        }

        MaterialButton btnSaveBudget = findViewById(R.id.btnSaveSettingsBudget);
        btnSaveBudget.setOnClickListener(v -> {
            String raw = etBudgetAmount.getText() != null ? etBudgetAmount.getText().toString().trim() : "";
            if (TextUtils.isEmpty(raw)) {
                Toast.makeText(this, R.string.budget_dialog_toast_invalid, Toast.LENGTH_SHORT).show();
                return;
            }
            try {
                double amount = Double.parseDouble(raw);
                if (amount <= 0) {
                    Toast.makeText(this, R.string.budget_dialog_toast_must_be_positive, Toast.LENGTH_SHORT).show();
                    return;
                }
                repository.saveMonthlyBudget(sessionManager.getUserId(), monthYear, amount);
                Toast.makeText(this, R.string.budget_dialog_toast_saved, Toast.LENGTH_SHORT).show();
            } catch (NumberFormatException e) {
                Toast.makeText(this, R.string.budget_dialog_toast_invalid, Toast.LENGTH_SHORT).show();
            }
        });
    }

    private void setupCategoriesSection() {
        MaterialButton btnAddCategory = findViewById(R.id.btnAddCategory);
        btnAddCategory.setOnClickListener(v -> {
            String name = etNewCategory.getText() != null ? etNewCategory.getText().toString().trim() : "";
            if (TextUtils.isEmpty(name)) {
                Toast.makeText(this, R.string.expense_settings_category_empty, Toast.LENGTH_SHORT).show();
                return;
            }
            long id = repository.addCategory(sessionManager.getUserId(), name);
            if (id > 0) {
                etNewCategory.setText("");
                renderCategories();
                Toast.makeText(this, R.string.expense_settings_category_added, Toast.LENGTH_SHORT).show();
            } else {
                Toast.makeText(this, R.string.expense_settings_category_exists, Toast.LENGTH_SHORT).show();
            }
        });
        renderCategories();
    }

    private void renderCategories() {
        llCategoriesList.removeAllViews();
        long userId = sessionManager.getUserId();
        List<Category> categories = repository.getCategories(userId);
        LayoutInflater inflater = LayoutInflater.from(this);

        for (final Category category : categories) {
            View row = inflater.inflate(R.layout.item_category_manage, llCategoriesList, false);
            View colorDot = row.findViewById(R.id.viewCategoryColor);
            TextView tvName = row.findViewById(R.id.tvCategoryName);
            MaterialButton btnDelete = row.findViewById(R.id.btnDeleteCategory);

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
