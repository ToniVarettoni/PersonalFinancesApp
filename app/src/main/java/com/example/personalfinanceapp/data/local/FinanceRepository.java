package com.example.personalfinanceapp.data.local;

import android.content.Context;

import com.example.personalfinanceapp.data.model.Category;
import com.example.personalfinanceapp.data.model.ChartAggregate;
import com.example.personalfinanceapp.data.model.ExchangeRate;
import com.example.personalfinanceapp.data.model.Expense;
import com.example.personalfinanceapp.data.model.MonthlyBudget;
import com.example.personalfinanceapp.data.model.RecurringExpense;
import com.example.personalfinanceapp.data.model.User;
import com.example.personalfinanceapp.util.CurrencyUtils;
import com.example.personalfinanceapp.util.PasswordUtils;

import java.util.ArrayList;
import java.util.Calendar;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Capa Repository que encapsula el acceso a SQLite a través de FinanceDbHelper.
 */
public class FinanceRepository {

    private final FinanceDbHelper dbHelper;

    public FinanceRepository(Context context) {
        this.dbHelper = FinanceDbHelper.getInstance(context);
    }

    private static final String[] CUSTOM_CATEGORY_COLORS = {
            "#FF5722", "#2196F3", "#FFC107", "#9C27B0",
            "#00BCD4", "#E91E63", "#8BC34A", "#FF9800",
            "#3F51B5", "#009688", "#607D8B"
    };

    // ==================== AUTH & USERS ====================

    public long registerUser(String name, String email, String plainPassword, String baseCurrency) {
        if (dbHelper.getUserByEmail(email) != null) {
            return -1;
        }
        User user = new User();
        user.setName(name.trim());
        user.setEmail(email.trim().toLowerCase(Locale.ROOT));
        user.setPasswordHash(PasswordUtils.sha256(plainPassword));
        user.setBaseCurrency(baseCurrency.toUpperCase(Locale.ROOT));
        long id = dbHelper.insertUser(user);
        if (id > 0) {
            seedDefaultCategoriesIfEmpty(id);
        }
        return id;
    }

    public User login(String email, String plainPassword) {
        String hash = PasswordUtils.sha256(plainPassword);
        return dbHelper.authenticateUser(email.trim().toLowerCase(Locale.ROOT), hash);
    }

    public User getUserById(long userId) {
        return dbHelper.getUserById(userId);
    }

    public void updateBaseCurrency(long userId, String baseCurrency) {
        dbHelper.updateUserBaseCurrency(userId, baseCurrency.toUpperCase(Locale.ROOT));
        dbHelper.clearExchangeRates();
    }

    // ==================== MONTHLY BUDGET ====================

    public long saveMonthlyBudget(long userId, String monthYear, double totalAmount) {
        return dbHelper.upsertMonthlyBudget(userId, monthYear, totalAmount);
    }

    public MonthlyBudget getMonthlyBudget(long userId, String monthYear) {
        return dbHelper.getMonthlyBudget(userId, monthYear);
    }

    public double getCurrentMonthSpent(long userId) {
        long[] bounds = getCurrentMonthBounds();
        return dbHelper.getTotalSpentInRange(userId, bounds[0], bounds[1]);
    }

    // ==================== EXPENSES ====================

    public long addExpense(Expense expense) {
        return dbHelper.insertExpense(expense);
    }

    public int updateExpense(Expense expense) {
        return dbHelper.updateExpense(expense);
    }

    public int deleteExpense(long expenseId) {
        return dbHelper.deleteExpense(expenseId);
    }

    public Expense getExpenseById(long expenseId) {
        return dbHelper.getExpenseById(expenseId);
    }

    public List<Expense> getAllExpenses(long userId) {
        return dbHelper.getExpensesByUser(userId);
    }

    public List<Expense> getCurrentMonthExpenses(long userId) {
        long[] bounds = getCurrentMonthBounds();
        return dbHelper.getExpensesByUserInRange(userId, bounds[0], bounds[1]);
    }

    public List<Expense> getRecentExpenses(long userId, int limit) {
        List<Expense> all = dbHelper.getExpensesByUser(userId);
        if (all.size() <= limit) {
            return all;
        }
        return new ArrayList<>(all.subList(0, limit));
    }

    public boolean isRecurringAppliedThisMonth(long userId, String title) {
        long[] bounds = getCurrentMonthBounds();
        return dbHelper.hasRecurringExpenseAppliedInRange(userId, title, bounds[0], bounds[1]);
    }

    // ==================== AGGREGATIONS ====================

    public List<ChartAggregate> getCurrentMonthSpentByCategory(long userId) {
        long[] bounds = getCurrentMonthBounds();
        return dbHelper.getSpentByCategory(userId, bounds[0], bounds[1]);
    }

    public List<ChartAggregate> getCurrentMonthSpentByDate(long userId) {
        long[] bounds = getCurrentMonthBounds();
        return dbHelper.getSpentByDate(userId, bounds[0], bounds[1]);
    }

    public List<ChartAggregate> getCurrentMonthSpentByCurrency(long userId) {
        long[] bounds = getCurrentMonthBounds();
        return dbHelper.getSpentByCurrency(userId, bounds[0], bounds[1]);
    }

    // ==================== RECURRING EXPENSES ====================

    public long addRecurringExpense(RecurringExpense item) {
        return dbHelper.insertRecurringExpense(item);
    }

    public int updateRecurringExpense(RecurringExpense item) {
        return dbHelper.updateRecurringExpense(item);
    }

    public int deleteRecurringExpense(long id) {
        return dbHelper.deleteRecurringExpense(id);
    }

    public List<RecurringExpense> getRecurringExpenses(long userId) {
        return dbHelper.getRecurringExpensesByUser(userId);
    }

    public List<RecurringExpense> getActiveRecurringExpenses(long userId) {
        return dbHelper.getActiveRecurringExpensesByUser(userId);
    }

    // ==================== EXCHANGE RATES ====================

    public void saveExchangeRates(Map<String, Double> ratesToBase, long timestamp) {
        dbHelper.upsertExchangeRates(ratesToBase, timestamp);
    }

    public ExchangeRate getExchangeRate(String currencyCode) {
        return dbHelper.getExchangeRate(currencyCode);
    }

    public List<ExchangeRate> getAllExchangeRates() {
        return dbHelper.getAllExchangeRates();
    }

    // ==================== CATEGORIES ====================

    public void seedDefaultCategoriesIfEmpty(long userId) {
        if (dbHelper.getCategoriesByUser(userId).isEmpty()) {
            for (String cat : CurrencyUtils.EXPENSE_CATEGORIES) {
                dbHelper.insertCategory(
                        userId,
                        cat,
                        CurrencyUtils.getCategoryColor(cat),
                        CurrencyUtils.getCategoryEmoji(cat)
                );
            }
        }
    }

    public List<Category> getCategories(long userId) {
        List<Category> list = dbHelper.getCategoriesByUser(userId);
        if (list.isEmpty()) {
            seedDefaultCategoriesIfEmpty(userId);
            list = dbHelper.getCategoriesByUser(userId);
        }
        return list;
    }

    public List<String> getCategoryNames(long userId) {
        List<Category> categories = getCategories(userId);
        List<String> names = new ArrayList<>();
        for (Category c : categories) {
            names.add(c.getName());
        }
        return names;
    }

    public Map<String, String> getCategoryColorMap(long userId) {
        Map<String, String> map = new HashMap<>();
        for (Category c : getCategories(userId)) {
            map.put(c.getName(), c.getColorHex());
        }
        return map;
    }

    public Map<String, String> getCategoryEmojiMap(long userId) {
        Map<String, String> map = new HashMap<>();
        for (Category c : getCategories(userId)) {
            map.put(c.getName(), c.getEmoji());
        }
        return map;
    }

    public long addCategory(long userId, String name, String emoji) {
        List<Category> existing = dbHelper.getCategoriesByUser(userId);
        String color = CUSTOM_CATEGORY_COLORS[existing.size() % CUSTOM_CATEGORY_COLORS.length];
        return dbHelper.insertCategory(userId, name, color, emoji);
    }

    public int deleteCategory(long categoryId) {
        return dbHelper.deleteCategory(categoryId);
    }

    /**
     * Convierte un monto desde currencyCode a la moneda base usando la caché local.
     * Si no existe la tasa en caché, retorna -1.
     */
    public double convertToBaseCurrency(double amount, String fromCurrency, String baseCurrency) {
        if (fromCurrency.equalsIgnoreCase(baseCurrency)) {
            return amount;
        }
        ExchangeRate rate = dbHelper.getExchangeRate(fromCurrency);
        if (rate == null || rate.getRateToBase() <= 0) {
            return -1;
        }
        return amount * rate.getRateToBase();
    }

    // ==================== DATE HELPERS ====================

    public static String getCurrentMonthYearKey() {
        Calendar cal = Calendar.getInstance();
        return String.format(Locale.US, "%04d-%02d",
                cal.get(Calendar.YEAR), cal.get(Calendar.MONTH) + 1);
    }

    public static long[] getCurrentMonthBounds() {
        Calendar start = Calendar.getInstance();
        start.set(Calendar.DAY_OF_MONTH, 1);
        start.set(Calendar.HOUR_OF_DAY, 0);
        start.set(Calendar.MINUTE, 0);
        start.set(Calendar.SECOND, 0);
        start.set(Calendar.MILLISECOND, 0);

        Calendar end = (Calendar) start.clone();
        end.add(Calendar.MONTH, 1);

        return new long[]{start.getTimeInMillis(), end.getTimeInMillis()};
    }
}
