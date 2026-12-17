package com.example.personalfinanceapp.ui.settings;

import android.content.Intent;
import android.content.res.ColorStateList;
import android.os.Bundle;
import android.widget.Button;
import android.widget.TextView;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import androidx.core.view.ViewCompat;

import com.example.personalfinanceapp.R;
import com.example.personalfinanceapp.data.local.FinanceRepository;
import com.example.personalfinanceapp.data.local.SessionManager;
import com.example.personalfinanceapp.data.model.ChartAggregate;
import com.example.personalfinanceapp.data.model.MonthlyBudget;
import com.example.personalfinanceapp.ui.auth.LoginActivity;
import com.example.personalfinanceapp.ui.common.BottomNavHelper;
import com.example.personalfinanceapp.ui.rates.ExchangeRatesActivity;
import com.example.personalfinanceapp.ui.recurring.RecurringExpensesActivity;
import com.example.personalfinanceapp.util.CurrencyUtils;
import com.google.android.material.button.MaterialButton;

import java.util.List;

/**
 * Pantalla de configuración minimalista con saludo al usuario y opciones principales.
 */
public class SettingsActivity extends AppCompatActivity {

    private SessionManager sessionManager;
    private FinanceRepository repository;
    private TextView tvGreeting;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_settings);

        sessionManager = new SessionManager(this);
        repository = new FinanceRepository(this);

        tvGreeting = findViewById(R.id.tvSettingsGreeting);
        MaterialButton btnEditExpenseInfo = findViewById(R.id.btnSettingsEditExpenseInfo);
        MaterialButton btnRecurring = findViewById(R.id.btnSettingsRecurring);
        MaterialButton btnViewRates = findViewById(R.id.btnSettingsViewRates);
        MaterialButton btnShareSummary = findViewById(R.id.btnSettingsShareSummary);
        MaterialButton btnLogout = findViewById(R.id.btnSettingsLogout);

        btnEditExpenseInfo.setOnClickListener(v ->
                startActivity(new Intent(this, ExpenseSettingsActivity.class)));

        btnRecurring.setOnClickListener(v ->
                startActivity(new Intent(this, RecurringExpensesActivity.class)));

        btnViewRates.setOnClickListener(v ->
                startActivity(new Intent(this, ExchangeRatesActivity.class)));

        btnShareSummary.setOnClickListener(v -> shareMonthlySummary());

        btnLogout.setOnClickListener(v -> showLogoutConfirmationDialog());

        BottomNavHelper.setup(this, BottomNavHelper.Tab.SETTINGS);
    }

    @Override
    protected void onNewIntent(Intent intent) {
        super.onNewIntent(intent);
        setIntent(intent);
    }

    @Override
    protected void onResume() {
        super.onResume();
        BottomNavHelper.setup(this, BottomNavHelper.Tab.SETTINGS);
        tvGreeting.setText(getString(R.string.settings_greeting, sessionManager.getUserName()));
    }

    private void showLogoutConfirmationDialog() {
        AlertDialog dialog = new AlertDialog.Builder(this)
                .setTitle(R.string.main_logout_dialog_title)
                .setMessage(R.string.main_logout_dialog_msg)
                .setPositiveButton(R.string.settings_btn_logout, (d, which) -> {
                    sessionManager.clearSession();
                    Intent intent = new Intent(this, LoginActivity.class);
                    intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
                    startActivity(intent);
                    finish();
                })
                .setNegativeButton(R.string.common_cancel, null)
                .create();

        dialog.setOnShowListener(d -> {
            Button positiveButton = dialog.getButton(AlertDialog.BUTTON_POSITIVE);
            if (positiveButton != null) {
                int red = ContextCompat.getColor(this, R.color.danger);
                int white = ContextCompat.getColor(this, R.color.white);
                ViewCompat.setBackgroundTintList(positiveButton, ColorStateList.valueOf(red));
                positiveButton.setBackgroundColor(red);
                positiveButton.setTextColor(white);
            }
        });
        dialog.show();
    }

    private void shareMonthlySummary() {
        long userId = sessionManager.getUserId();
        String baseCurrency = sessionManager.getBaseCurrency();
        String monthYear = FinanceRepository.getCurrentMonthYearKey();

        MonthlyBudget budget = repository.getMonthlyBudget(userId, monthYear);
        double totalBudget = budget != null ? budget.getTotalAmount() : 0.0;
        double totalSpent = repository.getCurrentMonthSpent(userId);
        double available = Math.max(0.0, totalBudget - totalSpent);
        List<ChartAggregate> categories = repository.getCurrentMonthSpentByCategory(userId);

        StringBuilder sb = new StringBuilder();
        sb.append(getString(R.string.main_share_summary_title, monthYear)).append("\n");
        sb.append(getString(R.string.main_share_summary_budget, CurrencyUtils.formatAmount(totalBudget, baseCurrency))).append("\n");
        sb.append(getString(R.string.main_share_summary_spent, CurrencyUtils.formatAmount(totalSpent, baseCurrency))).append("\n");
        sb.append(getString(R.string.main_share_summary_available, CurrencyUtils.formatAmount(available, baseCurrency))).append("\n\n");
        sb.append(getString(R.string.main_share_summary_by_category)).append("\n");
        if (categories.isEmpty()) {
            sb.append(getString(R.string.main_share_summary_no_expenses)).append("\n");
        } else {
            for (ChartAggregate item : categories) {
                sb.append(getString(R.string.main_share_summary_item, item.getLabel(),
                        CurrencyUtils.formatAmount(item.getTotalAmount(), baseCurrency))).append("\n");
            }
        }

        Intent shareIntent = new Intent(Intent.ACTION_SEND);
        shareIntent.setType("text/plain");
        shareIntent.putExtra(Intent.EXTRA_SUBJECT, getString(R.string.main_share_summary_title, monthYear));
        shareIntent.putExtra(Intent.EXTRA_TEXT, sb.toString());
        startActivity(Intent.createChooser(shareIntent, getString(R.string.main_share_chooser_title)));
    }
}
