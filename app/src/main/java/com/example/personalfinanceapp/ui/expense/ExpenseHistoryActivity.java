package com.example.personalfinanceapp.ui.expense;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.ListView;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;

import com.example.personalfinanceapp.R;
import com.example.personalfinanceapp.data.local.FinanceRepository;
import com.example.personalfinanceapp.data.local.SessionManager;
import com.example.personalfinanceapp.data.model.ChartAggregate;
import com.example.personalfinanceapp.data.model.Expense;
import com.example.personalfinanceapp.data.model.MonthlyBudget;
import com.example.personalfinanceapp.util.CurrencyUtils;
import com.google.android.material.appbar.MaterialToolbar;
import com.google.android.material.button.MaterialButton;

import java.util.List;
import java.util.Map;

/**
 * Historial de gastos utilizando ListView + ExpenseCustomAdapter (BaseAdapter).
 */
public class ExpenseHistoryActivity extends AppCompatActivity {

    public static final String EXTRA_EXPENSE_ID = "expense_id";

    private FinanceRepository repository;
    private SessionManager sessionManager;
    private ListView lvExpenses;
    private TextView tvEmpty;
    private List<Expense> currentExpenses;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_expense_history);

        repository = new FinanceRepository(this);
        sessionManager = new SessionManager(this);

        MaterialToolbar toolbar = findViewById(R.id.toolbarHistory);
        toolbar.setNavigationOnClickListener(v -> finish());

        lvExpenses = findViewById(R.id.lvExpenses);
        tvEmpty = findViewById(R.id.tvHistoryEmpty);
        MaterialButton btnShareSummary = findViewById(R.id.btnHistoryShareSummary);

        lvExpenses.setOnItemClickListener((parent, view, position, id) -> {
            if (currentExpenses != null && position < currentExpenses.size()) {
                Expense selected = currentExpenses.get(position);
                Intent intent = new Intent(ExpenseHistoryActivity.this, ExpenseDetailActivity.class);
                intent.putExtra(EXTRA_EXPENSE_ID, selected.getId());
                startActivity(intent);
            }
        });

        btnShareSummary.setOnClickListener(v -> shareMonthlySummary());
    }

    @Override
    protected void onResume() {
        super.onResume();
        loadExpenses();
    }

    private void loadExpenses() {
        long userId = sessionManager.getUserId();
        String baseCurrency = sessionManager.getBaseCurrency();
        currentExpenses = repository.getAllExpenses(userId);

        if (currentExpenses.isEmpty()) {
            tvEmpty.setVisibility(View.VISIBLE);
            lvExpenses.setVisibility(View.GONE);
        } else {
            tvEmpty.setVisibility(View.GONE);
            lvExpenses.setVisibility(View.VISIBLE);
            Map<String, String> emojiMap = repository.getCategoryEmojiMap(userId);
            ExpenseCustomAdapter adapter = new ExpenseCustomAdapter(this, currentExpenses, baseCurrency, emojiMap);
            lvExpenses.setAdapter(adapter);
        }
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
        sb.append(getString(R.string.expense_history_share_summary_title, monthYear)).append("\n");
        sb.append(getString(R.string.expense_history_share_summary_budget, CurrencyUtils.formatAmount(totalBudget, baseCurrency))).append("\n");
        sb.append(getString(R.string.expense_history_share_summary_spent, CurrencyUtils.formatAmount(totalSpent, baseCurrency))).append("\n");
        sb.append(getString(R.string.expense_history_share_summary_available, CurrencyUtils.formatAmount(available, baseCurrency))).append("\n\n");
        sb.append(getString(R.string.expense_history_share_summary_by_category)).append("\n");
        for (ChartAggregate item : categories) {
            sb.append(getString(R.string.expense_history_share_summary_item, item.getLabel(),
                    CurrencyUtils.formatAmount(item.getTotalAmount(), baseCurrency))).append("\n");
        }

        Intent shareIntent = new Intent(Intent.ACTION_SEND);
        shareIntent.setType("text/plain");
        shareIntent.putExtra(Intent.EXTRA_SUBJECT, getString(R.string.expense_history_share_summary_title, monthYear));
        shareIntent.putExtra(Intent.EXTRA_TEXT, sb.toString());
        startActivity(Intent.createChooser(shareIntent, getString(R.string.main_share_chooser_title)));
    }
}
