package com.example.personalfinanceapp.ui.recurring;

import android.app.DatePickerDialog;
import android.os.Bundle;
import android.text.TextUtils;
import android.widget.ArrayAdapter;
import android.widget.EditText;
import android.widget.ListView;
import android.widget.Spinner;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.example.personalfinanceapp.R;
import com.example.personalfinanceapp.data.local.FinanceRepository;
import com.example.personalfinanceapp.data.local.SessionManager;
import com.example.personalfinanceapp.data.model.Expense;
import com.example.personalfinanceapp.data.model.MonthlyBudget;
import com.example.personalfinanceapp.data.model.RecurringExpense;
import com.example.personalfinanceapp.util.CurrencySpinnerAdapter;
import com.example.personalfinanceapp.util.CurrencyUtils;
import com.google.android.material.appbar.MaterialToolbar;
import com.google.android.material.button.MaterialButton;

import java.util.Calendar;
import java.util.List;

/**
 * Gestión de gastos recurrentes y suscripciones mensuales.
 */
public class RecurringExpensesActivity extends AppCompatActivity {

    private EditText etTitle;
    private EditText etAmount;
    private EditText etBillingDay;
    private Spinner spCurrency;
    private Spinner spCategory;
    private ListView lvRecurring;

    private FinanceRepository repository;
    private SessionManager sessionManager;
    private int selectedBillingDay = -1;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_recurring_expenses);

        repository = new FinanceRepository(this);
        sessionManager = new SessionManager(this);

        MaterialToolbar toolbar = findViewById(R.id.toolbarRecurring);
        toolbar.setNavigationOnClickListener(v -> finish());

        bindViews();
        setupSpinners();
        setupListeners();
        loadRecurringList();
    }

    private void bindViews() {
        etTitle = findViewById(R.id.etRecurringTitle);
        etAmount = findViewById(R.id.etRecurringAmount);
        etBillingDay = findViewById(R.id.etRecurringDay);
        spCurrency = findViewById(R.id.spRecurringCurrency);
        spCategory = findViewById(R.id.spRecurringCategory);
        lvRecurring = findViewById(R.id.lvRecurringExpenses);
    }

    private void setupSpinners() {
        CurrencySpinnerAdapter currencyAdapter = new CurrencySpinnerAdapter(this, CurrencyUtils.SUPPORTED_CURRENCIES);
        spCurrency.setAdapter(currencyAdapter);

        ArrayAdapter<String> categoryAdapter = new ArrayAdapter<>(
                this, android.R.layout.simple_spinner_item, CurrencyUtils.EXPENSE_CATEGORIES);
        categoryAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spCategory.setAdapter(categoryAdapter);
        int subsIndex = CurrencyUtils.EXPENSE_CATEGORIES.indexOf("Suscripciones");
        if (subsIndex >= 0) {
            spCategory.setSelection(subsIndex);
        }
    }

    private void setupListeners() {
        MaterialButton btnAdd = findViewById(R.id.btnAddRecurring);
        MaterialButton btnApplyMonth = findViewById(R.id.btnApplyRecurringMonth);

        etBillingDay.setOnClickListener(v -> showDatePickerDialog());
        btnAdd.setOnClickListener(v -> addRecurringExpense());
        btnApplyMonth.setOnClickListener(v -> applyRecurringToCurrentMonth());
    }

    private void showDatePickerDialog() {
        Calendar calendar = Calendar.getInstance();
        int year = calendar.get(Calendar.YEAR);
        int month = calendar.get(Calendar.MONTH);
        int day = calendar.get(Calendar.DAY_OF_MONTH);

        DatePickerDialog datePickerDialog = new DatePickerDialog(this,
                (view, selectedYear, selectedMonth, dayOfMonth) -> {
                    selectedBillingDay = dayOfMonth;
                    etBillingDay.setText("Día " + selectedBillingDay);
                }, year, month, day);

        datePickerDialog.setTitle("Selecciona el día de cobro");
        datePickerDialog.show();
    }

    private void addRecurringExpense() {
        String title = etTitle.getText().toString().trim();
        String rawAmount = etAmount.getText().toString().trim();
        String currency = (String) spCurrency.getSelectedItem();
        String category = (String) spCategory.getSelectedItem();

        if (TextUtils.isEmpty(title) || TextUtils.isEmpty(rawAmount) || selectedBillingDay <= 0) {
            Toast.makeText(this, "Completa todos los campos y selecciona el día de cobro", Toast.LENGTH_SHORT).show();
            return;
        }

        double amount;
        try {
            amount = Double.parseDouble(rawAmount);
        } catch (NumberFormatException e) {
            Toast.makeText(this, "Monto inválido", Toast.LENGTH_SHORT).show();
            return;
        }

        if (amount <= 0) {
            Toast.makeText(this, "El monto debe ser mayor a 0", Toast.LENGTH_SHORT).show();
            return;
        }

        RecurringExpense item = new RecurringExpense();
        item.setUserId(sessionManager.getUserId());
        item.setTitle(title);
        item.setAmountOriginal(amount);
        item.setCurrencyCode(currency);
        item.setCategory(category);
        item.setBillingDay(selectedBillingDay);
        item.setActive(true);

        repository.addRecurringExpense(item);
        etTitle.setText("");
        etAmount.setText("");
        etBillingDay.setText("");
        selectedBillingDay = -1;
        loadRecurringList();
        Toast.makeText(this, "Gasto recurrente guardado", Toast.LENGTH_SHORT).show();
    }

    private void applyRecurringToCurrentMonth() {
        long userId = sessionManager.getUserId();
        String baseCurrency = sessionManager.getBaseCurrency();
        List<RecurringExpense> activeList = repository.getActiveRecurringExpenses(userId);

        if (activeList.isEmpty()) {
            Toast.makeText(this, "No hay gastos recurrentes activos", Toast.LENGTH_SHORT).show();
            return;
        }

        String monthYear = FinanceRepository.getCurrentMonthYearKey();
        MonthlyBudget budget = repository.getMonthlyBudget(userId, monthYear);
        double totalBudget = budget != null ? budget.getTotalAmount() : 0.0;
        if (totalBudget <= 0) {
            Toast.makeText(this, "Define un presupuesto mensual antes de aplicar gastos.", Toast.LENGTH_LONG).show();
            return;
        }
        double available = totalBudget - repository.getCurrentMonthSpent(userId);

        int appliedCount = 0;
        int skippedByLimit = 0;
        for (RecurringExpense item : activeList) {
            if (repository.isRecurringAppliedThisMonth(userId, item.getTitle())) {
                continue;
            }
            double converted = repository.convertToBaseCurrency(
                    item.getAmountOriginal(), item.getCurrencyCode(), baseCurrency);
            if (converted < 0) {
                converted = item.getAmountOriginal();
            }

            if (converted > available + 0.001) {
                skippedByLimit++;
                continue;
            }

            Expense expense = new Expense();
            expense.setUserId(userId);
            expense.setTitle(item.getTitle());
            expense.setAmountOriginal(item.getAmountOriginal());
            expense.setCurrencyCode(item.getCurrencyCode());
            expense.setAmountConverted(converted);
            expense.setCategory(item.getCategory());
            expense.setDescription("Gasto recurrente mensual (día " + item.getBillingDay() + ")");
            expense.setDateTimestamp(System.currentTimeMillis());
            expense.setRecurring(true);

            repository.addExpense(expense);
            available -= converted;
            appliedCount++;
        }

        String msg;
        if (appliedCount > 0 && skippedByLimit == 0) {
            msg = "Se aplicaron " + appliedCount + " gastos recurrentes al mes";
        } else if (appliedCount > 0) {
            msg = "Se aplicaron " + appliedCount + " gastos; " + skippedByLimit + " omitidos por superar el saldo disponible";
        } else if (skippedByLimit > 0) {
            msg = "Saldo disponible insuficiente para aplicar los gastos recurrentes";
        } else {
            msg = "Todos los gastos recurrentes ya estaban aplicados este mes";
        }
        Toast.makeText(this, msg, Toast.LENGTH_LONG).show();
    }

    private void loadRecurringList() {
        List<RecurringExpense> items = repository.getRecurringExpenses(sessionManager.getUserId());
        RecurringExpenseAdapter adapter = new RecurringExpenseAdapter(this, items, item -> {
            repository.deleteRecurringExpense(item.getId());
            loadRecurringList();
            Toast.makeText(this, "Eliminado", Toast.LENGTH_SHORT).show();
        });
        lvRecurring.setAdapter(adapter);
    }
}
