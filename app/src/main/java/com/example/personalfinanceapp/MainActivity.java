package com.example.personalfinanceapp;

import android.Manifest;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.graphics.Bitmap;
import android.os.Build;
import android.os.Bundle;
import android.view.View;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;

import com.example.personalfinanceapp.data.local.FinanceRepository;
import com.example.personalfinanceapp.data.local.SessionManager;
import com.example.personalfinanceapp.data.model.ChartAggregate;
import com.example.personalfinanceapp.data.model.Expense;
import com.example.personalfinanceapp.data.model.MonthlyBudget;
import com.example.personalfinanceapp.data.remote.QuickChartRequest;
import com.example.personalfinanceapp.ui.auth.LoginActivity;
import com.example.personalfinanceapp.ui.common.BottomNavHelper;
import com.example.personalfinanceapp.ui.expense.AddExpenseActivity;
import com.example.personalfinanceapp.ui.expense.ExpenseCustomAdapter;
import com.example.personalfinanceapp.ui.expense.ExpenseDetailActivity;
import com.example.personalfinanceapp.ui.expense.ExpenseHistoryActivity;
import com.example.personalfinanceapp.util.ChartBuilderHelper;
import com.example.personalfinanceapp.util.CurrencyUtils;
import com.example.personalfinanceapp.util.NotificationHelper;
import com.example.personalfinanceapp.worker.ExchangeRateSyncWorker;
import com.google.android.material.button.MaterialButton;

import java.util.List;
import java.util.Map;

/**
 * Pantalla principal minimalista (Home):
 * - Gráfico de anillo a ancho completo (sin caja flotante).
 * - Últimos 5 gastos y acceso al historial completo.
 * - Botón para añadir gasto y barra inferior de 3 iconos.
 */
public class MainActivity extends AppCompatActivity {

    private static final int RECENT_EXPENSES_LIMIT = 5;

    private SessionManager sessionManager;
    private FinanceRepository repository;

    private TextView tvCurrentMonth;
    private TextView tvBudgetTotal;
    private TextView tvBudgetSpent;
    private TextView tvBudgetAvailable;
    private ImageView ivDoughnutChart;
    private ProgressBar pbChartLoading;
    private LinearLayout llRecentExpenses;
    private TextView tvEmptyExpenses;

    private final ActivityResultLauncher<String> notificationPermissionLauncher =
            registerForActivityResult(new ActivityResultContracts.RequestPermission(), granted -> {
                // NotificationHelper verifica el permiso antes de publicar.
            });

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        sessionManager = new SessionManager(this);
        if (!sessionManager.isLoggedIn()) {
            startActivity(new Intent(this, LoginActivity.class));
            finish();
            return;
        }

        setContentView(R.layout.activity_main);
        repository = new FinanceRepository(this);
        NotificationHelper.createNotificationChannel(this);
        requestNotificationPermissionIfNeeded();
        ExchangeRateSyncWorker.schedulePeriodicSync(this);

        if (repository.getAllExchangeRates().isEmpty()) {
            ExchangeRateSyncWorker.triggerImmediateSync(this);
        }

        bindViews();
        setupListeners();
        BottomNavHelper.setup(this, BottomNavHelper.Tab.HOME);
    }

    @Override
    protected void onNewIntent(Intent intent) {
        super.onNewIntent(intent);
        setIntent(intent);
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (sessionManager != null && sessionManager.isLoggedIn()) {
            BottomNavHelper.setup(this, BottomNavHelper.Tab.HOME);
            refreshDashboard();
        }
    }

    private void bindViews() {
        tvCurrentMonth = findViewById(R.id.tvCurrentMonth);
        tvBudgetTotal = findViewById(R.id.tvBudgetTotal);
        tvBudgetSpent = findViewById(R.id.tvBudgetSpent);
        tvBudgetAvailable = findViewById(R.id.tvBudgetAvailable);
        ivDoughnutChart = findViewById(R.id.ivDoughnutChart);
        pbChartLoading = findViewById(R.id.pbChartLoading);
        llRecentExpenses = findViewById(R.id.llRecentExpenses);
        tvEmptyExpenses = findViewById(R.id.tvHomeEmptyExpenses);
    }

    private void setupListeners() {
        TextView tvViewFullHistory = findViewById(R.id.tvViewFullHistory);
        MaterialButton btnAddExpense = findViewById(R.id.btnNavAddExpense);

        tvViewFullHistory.setOnClickListener(v ->
                startActivity(new Intent(this, ExpenseHistoryActivity.class)));

        btnAddExpense.setOnClickListener(v ->
                startActivity(new Intent(this, AddExpenseActivity.class)));
    }

    private void refreshDashboard() {
        long userId = sessionManager.getUserId();
        String baseCurrency = sessionManager.getBaseCurrency();
        String monthYear = FinanceRepository.getCurrentMonthYearKey();

        tvCurrentMonth.setText(getString(R.string.main_period_format, monthYear, baseCurrency));

        MonthlyBudget budget = repository.getMonthlyBudget(userId, monthYear);
        double totalBudget = budget != null ? budget.getTotalAmount() : 0.0;
        double totalSpent = repository.getCurrentMonthSpent(userId);
        double available = Math.max(0.0, totalBudget - totalSpent);

        tvBudgetAvailable.setText(CurrencyUtils.formatAmount(available, baseCurrency));
        tvBudgetTotal.setText(getString(R.string.main_label_budget_total) + ": "
                + CurrencyUtils.formatAmount(totalBudget, baseCurrency));
        tvBudgetSpent.setText(getString(R.string.main_label_budget_spent) + ": "
                + CurrencyUtils.formatAmount(totalSpent, baseCurrency));

        List<ChartAggregate> spentByCategory = repository.getCurrentMonthSpentByCategory(userId);
        Map<String, String> categoryColors = repository.getCategoryColorMap(userId);
        loadDoughnutChart(available, spentByCategory, baseCurrency, categoryColors);

        renderRecentExpenses(userId, baseCurrency);
    }

    private void renderRecentExpenses(long userId, String baseCurrency) {
        llRecentExpenses.removeAllViews();
        List<Expense> recent = repository.getRecentExpenses(userId, RECENT_EXPENSES_LIMIT);
        if (recent.isEmpty()) {
            tvEmptyExpenses.setVisibility(View.VISIBLE);
            return;
        }
        tvEmptyExpenses.setVisibility(View.GONE);
        Map<String, String> emojiMap = repository.getCategoryEmojiMap(userId);
        ExpenseCustomAdapter adapter = new ExpenseCustomAdapter(this, recent, baseCurrency, emojiMap);
        for (int i = 0; i < adapter.getCount(); i++) {
            final Expense expense = adapter.getItem(i);
            View row = adapter.getView(i, null, llRecentExpenses);
            row.setOnClickListener(v -> {
                Intent intent = new Intent(MainActivity.this, ExpenseDetailActivity.class);
                intent.putExtra(ExpenseHistoryActivity.EXTRA_EXPENSE_ID, expense.getId());
                startActivity(intent);
            });
            llRecentExpenses.addView(row);
        }
    }

    private void loadDoughnutChart(
            double available,
            List<ChartAggregate> spentByCategory,
            String baseCurrency,
            Map<String, String> categoryColors) {

        pbChartLoading.setVisibility(View.VISIBLE);
        QuickChartRequest request = ChartBuilderHelper.buildBudgetDoughnutChart(
                available, spentByCategory, baseCurrency, categoryColors);

        ChartBuilderHelper.fetchChartBitmap(request, new ChartBuilderHelper.ChartCallback() {
            @Override
            public void onSuccess(Bitmap bitmap) {
                pbChartLoading.setVisibility(View.GONE);
                ivDoughnutChart.setImageBitmap(bitmap);
            }

            @Override
            public void onError(String message) {
                pbChartLoading.setVisibility(View.GONE);
                Toast.makeText(MainActivity.this, message, Toast.LENGTH_SHORT).show();
            }
        });
    }

    private void requestNotificationPermissionIfNeeded() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS)
                    != PackageManager.PERMISSION_GRANTED) {
                notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS);
            }
        }
    }
}
