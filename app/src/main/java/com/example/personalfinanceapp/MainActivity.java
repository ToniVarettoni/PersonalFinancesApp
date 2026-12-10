package com.example.personalfinanceapp;

import android.Manifest;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.content.res.ColorStateList;
import android.graphics.Bitmap;
import android.os.Build;
import android.os.Bundle;
import android.text.InputType;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import androidx.core.view.ViewCompat;

import com.example.personalfinanceapp.data.local.FinanceRepository;
import com.example.personalfinanceapp.data.local.SessionManager;
import com.example.personalfinanceapp.data.model.ChartAggregate;
import com.example.personalfinanceapp.data.model.MonthlyBudget;
import com.example.personalfinanceapp.data.remote.QuickChartRequest;
import com.example.personalfinanceapp.ui.analytics.AnalyticsActivity;
import com.example.personalfinanceapp.ui.auth.LoginActivity;
import com.example.personalfinanceapp.ui.expense.AddExpenseActivity;
import com.example.personalfinanceapp.ui.expense.ExpenseHistoryActivity;
import com.example.personalfinanceapp.ui.recurring.RecurringExpensesActivity;
import com.example.personalfinanceapp.util.ChartBuilderHelper;
import com.example.personalfinanceapp.util.CurrencyUtils;
import com.example.personalfinanceapp.util.NotificationHelper;
import com.example.personalfinanceapp.worker.ExchangeRateSyncWorker;
import com.google.android.material.button.MaterialButton;

import java.util.List;

/**
 * Dashboard principal: gestión de presupuesto mensual, gráfico de anillo con QuickChart
 * y navegación hacia gastos, historial, suscripciones y estadísticas.
 */
public class MainActivity extends AppCompatActivity {

    private SessionManager sessionManager;
    private FinanceRepository repository;

    private TextView tvWelcomeUser;
    private TextView tvCurrentMonth;
    private TextView tvBudgetTotal;
    private TextView tvBudgetSpent;
    private TextView tvBudgetAvailable;
    private ImageView ivDoughnutChart;
    private ProgressBar pbChartLoading;

    private final ActivityResultLauncher<String> notificationPermissionLauncher =
            registerForActivityResult(new ActivityResultContracts.RequestPermission(), granted -> {
                // No-op: NotificationHelper checks permission before posting.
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
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (sessionManager != null && sessionManager.isLoggedIn()) {
            refreshDashboard();
        }
    }

    private void bindViews() {
        tvWelcomeUser = findViewById(R.id.tvWelcomeUser);
        tvCurrentMonth = findViewById(R.id.tvCurrentMonth);
        tvBudgetTotal = findViewById(R.id.tvBudgetTotal);
        tvBudgetSpent = findViewById(R.id.tvBudgetSpent);
        tvBudgetAvailable = findViewById(R.id.tvBudgetAvailable);
        ivDoughnutChart = findViewById(R.id.ivDoughnutChart);
        pbChartLoading = findViewById(R.id.pbChartLoading);
    }

    private void setupListeners() {
        MaterialButton btnEditBudget = findViewById(R.id.btnEditBudget);
        MaterialButton btnSyncRates = findViewById(R.id.btnSyncRates);
        MaterialButton btnLogout = findViewById(R.id.btnLogout);
        MaterialButton btnNavAddExpense = findViewById(R.id.btnNavAddExpense);
        MaterialButton btnNavHistory = findViewById(R.id.btnNavHistory);
        MaterialButton btnNavRecurring = findViewById(R.id.btnNavRecurring);
        MaterialButton btnNavAnalytics = findViewById(R.id.btnNavAnalytics);
        MaterialButton btnShareSummary = findViewById(R.id.btnShareMonthlySummary);

        btnEditBudget.setOnClickListener(v -> showEditBudgetDialog());

        btnSyncRates.setOnClickListener(v -> {
            ExchangeRateSyncWorker.triggerImmediateSync(this);
            Toast.makeText(this, "Sincronizando tasas de cambio...", Toast.LENGTH_SHORT).show();
        });

        btnLogout.setOnClickListener(v -> showLogoutConfirmationDialog());

        btnNavAddExpense.setOnClickListener(v ->
                startActivity(new Intent(this, AddExpenseActivity.class)));

        btnNavHistory.setOnClickListener(v ->
                startActivity(new Intent(this, ExpenseHistoryActivity.class)));

        btnNavRecurring.setOnClickListener(v ->
                startActivity(new Intent(this, RecurringExpensesActivity.class)));

        btnNavAnalytics.setOnClickListener(v ->
                startActivity(new Intent(this, AnalyticsActivity.class)));

        btnShareSummary.setOnClickListener(v -> shareMonthlySummary());
    }

    private void refreshDashboard() {
        long userId = sessionManager.getUserId();
        String baseCurrency = sessionManager.getBaseCurrency();
        String monthYear = FinanceRepository.getCurrentMonthYearKey();

        tvWelcomeUser.setText("Hola, " + sessionManager.getUserName());
        tvCurrentMonth.setText("Periodo: " + monthYear + " (" + baseCurrency + ")");

        MonthlyBudget budget = repository.getMonthlyBudget(userId, monthYear);
        double totalBudget = budget != null ? budget.getTotalAmount() : 0.0;
        double totalSpent = repository.getCurrentMonthSpent(userId);
        double available = Math.max(0.0, totalBudget - totalSpent);

        tvBudgetTotal.setText(CurrencyUtils.formatAmount(totalBudget, baseCurrency));
        tvBudgetSpent.setText(CurrencyUtils.formatAmount(totalSpent, baseCurrency));
        tvBudgetAvailable.setText(CurrencyUtils.formatAmount(available, baseCurrency));

        List<ChartAggregate> spentByCategory = repository.getCurrentMonthSpentByCategory(userId);
        loadDoughnutChart(available, spentByCategory, baseCurrency);
    }

    private void loadDoughnutChart(double available, List<ChartAggregate> spentByCategory, String baseCurrency) {
        pbChartLoading.setVisibility(View.VISIBLE);
        QuickChartRequest request = ChartBuilderHelper.buildBudgetDoughnutChart(
                available, spentByCategory, baseCurrency);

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

    private void showLogoutConfirmationDialog() {
        AlertDialog dialog = new AlertDialog.Builder(this)
                .setTitle("Cerrar sesión")
                .setMessage("Estás por cerrar sesión. ¿Deseas continuar?")
                .setPositiveButton("Cerrar sesión", (d, which) -> {
                    sessionManager.clearSession();
                    Intent intent = new Intent(this, LoginActivity.class);
                    intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
                    startActivity(intent);
                    finish();
                })
                .setNegativeButton("Cancelar", null)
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

    private void showEditBudgetDialog() {
        String monthYear = FinanceRepository.getCurrentMonthYearKey();
        MonthlyBudget current = repository.getMonthlyBudget(sessionManager.getUserId(), monthYear);

        EditText input = new EditText(this);
        input.setInputType(InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_FLAG_DECIMAL);
        input.setHint("Monto en " + sessionManager.getBaseCurrency());
        if (current != null) {
            input.setText(String.valueOf(current.getTotalAmount()));
        }

        new AlertDialog.Builder(this)
                .setTitle("Presupuesto de " + monthYear)
                .setView(input)
                .setPositiveButton("Guardar", (dialog, which) -> {
                    String raw = input.getText().toString().trim();
                    if (raw.isEmpty()) {
                        return;
                    }
                    try {
                        double amount = Double.parseDouble(raw);
                        if (amount < 0) {
                            Toast.makeText(this, "El monto debe ser positivo", Toast.LENGTH_SHORT).show();
                            return;
                        }
                        repository.saveMonthlyBudget(sessionManager.getUserId(), monthYear, amount);
                        refreshDashboard();
                    } catch (NumberFormatException e) {
                        Toast.makeText(this, "Monto inválido", Toast.LENGTH_SHORT).show();
                    }
                })
                .setNegativeButton("Cancelar", null)
                .show();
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
        sb.append("Resumen Financiero (").append(monthYear).append(")\n");
        sb.append("Presupuesto Total: ").append(CurrencyUtils.formatAmount(totalBudget, baseCurrency)).append("\n");
        sb.append("Total Gastado: ").append(CurrencyUtils.formatAmount(totalSpent, baseCurrency)).append("\n");
        sb.append("Saldo Restante: ").append(CurrencyUtils.formatAmount(available, baseCurrency)).append("\n\n");
        sb.append("Gastado por categoría:\n");
        if (categories.isEmpty()) {
            sb.append("- Sin gastos registrados\n");
        } else {
            for (ChartAggregate item : categories) {
                sb.append("- ").append(item.getLabel()).append(": ")
                        .append(CurrencyUtils.formatAmount(item.getTotalAmount(), baseCurrency)).append("\n");
            }
        }

        Intent shareIntent = new Intent(Intent.ACTION_SEND);
        shareIntent.setType("text/plain");
        shareIntent.putExtra(Intent.EXTRA_SUBJECT, "Resumen Mensual " + monthYear);
        shareIntent.putExtra(Intent.EXTRA_TEXT, sb.toString());
        startActivity(Intent.createChooser(shareIntent, "Compartir resumen mensual"));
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
