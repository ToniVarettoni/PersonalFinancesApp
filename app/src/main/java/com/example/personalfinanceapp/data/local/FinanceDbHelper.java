package com.example.personalfinanceapp.data.local;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;

import com.example.personalfinanceapp.data.model.Category;
import com.example.personalfinanceapp.data.model.ChartAggregate;
import com.example.personalfinanceapp.data.model.ExchangeRate;
import com.example.personalfinanceapp.data.model.Expense;
import com.example.personalfinanceapp.data.model.MonthlyBudget;
import com.example.personalfinanceapp.data.model.RecurringExpense;
import com.example.personalfinanceapp.data.model.User;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * Helper nativo de SQLite con el esquema completo de la aplicación y consultas CRUD/agregación.
 */
public class FinanceDbHelper extends SQLiteOpenHelper {

    private static final String DATABASE_NAME = "personal_finance.db";
    private static final int DATABASE_VERSION = 3;

    // Tabla users
    public static final String TABLE_USERS = "users";
    public static final String COL_USER_ID = "id";
    public static final String COL_USER_NAME = "name";
    public static final String COL_USER_EMAIL = "email";
    public static final String COL_USER_PASSWORD_HASH = "password_hash";
    public static final String COL_USER_BASE_CURRENCY = "base_currency";

    // Tabla monthly_budgets
    public static final String TABLE_MONTHLY_BUDGETS = "monthly_budgets";
    public static final String COL_BUDGET_ID = "id";
    public static final String COL_BUDGET_USER_ID = "user_id";
    public static final String COL_BUDGET_MONTH_YEAR = "month_year";
    public static final String COL_BUDGET_TOTAL_AMOUNT = "total_amount";

    // Tabla expenses
    public static final String TABLE_EXPENSES = "expenses";
    public static final String COL_EXPENSE_ID = "id";
    public static final String COL_EXPENSE_USER_ID = "user_id";
    public static final String COL_EXPENSE_TITLE = "title";
    public static final String COL_EXPENSE_AMOUNT_ORIGINAL = "amount_original";
    public static final String COL_EXPENSE_CURRENCY_CODE = "currency_code";
    public static final String COL_EXPENSE_AMOUNT_CONVERTED = "amount_converted";
    public static final String COL_EXPENSE_CATEGORY = "category";
    public static final String COL_EXPENSE_DESCRIPTION = "description";
    public static final String COL_EXPENSE_IMAGE_URI = "image_uri";
    public static final String COL_EXPENSE_DATE_TIMESTAMP = "date_timestamp";
    public static final String COL_EXPENSE_IS_RECURRING = "is_recurring";

    // Tabla recurring_expenses
    public static final String TABLE_RECURRING_EXPENSES = "recurring_expenses";
    public static final String COL_RECURRING_ID = "id";
    public static final String COL_RECURRING_USER_ID = "user_id";
    public static final String COL_RECURRING_TITLE = "title";
    public static final String COL_RECURRING_AMOUNT_ORIGINAL = "amount_original";
    public static final String COL_RECURRING_CURRENCY_CODE = "currency_code";
    public static final String COL_RECURRING_CATEGORY = "category";
    public static final String COL_RECURRING_BILLING_DAY = "billing_day";
    public static final String COL_RECURRING_ACTIVE = "active";

    // Tabla exchange_rates
    public static final String TABLE_EXCHANGE_RATES = "exchange_rates";
    public static final String COL_RATE_CURRENCY_CODE = "currency_code";
    public static final String COL_RATE_TO_BASE = "rate_to_base";
    public static final String COL_RATE_LAST_UPDATED = "last_updated";

    // Tabla categories
    public static final String TABLE_CATEGORIES = "categories";
    public static final String COL_CATEGORY_ID = "id";
    public static final String COL_CATEGORY_USER_ID = "user_id";
    public static final String COL_CATEGORY_NAME = "name";
    public static final String COL_CATEGORY_COLOR_HEX = "color_hex";
    public static final String COL_CATEGORY_EMOJI = "emoji";

    private static volatile FinanceDbHelper instance;

    public static FinanceDbHelper getInstance(Context context) {
        if (instance == null) {
            synchronized (FinanceDbHelper.class) {
                if (instance == null) {
                    instance = new FinanceDbHelper(context.getApplicationContext());
                }
            }
        }
        return instance;
    }

    private FinanceDbHelper(Context context) {
        super(context, DATABASE_NAME, null, DATABASE_VERSION);
    }

    @Override
    public void onConfigure(SQLiteDatabase db) {
        super.onConfigure(db);
        db.setForeignKeyConstraintsEnabled(true);
    }

    @Override
    public void onCreate(SQLiteDatabase db) {
        db.execSQL("CREATE TABLE " + TABLE_USERS + " ("
                + COL_USER_ID + " INTEGER PRIMARY KEY AUTOINCREMENT, "
                + COL_USER_NAME + " TEXT NOT NULL, "
                + COL_USER_EMAIL + " TEXT NOT NULL UNIQUE, "
                + COL_USER_PASSWORD_HASH + " TEXT NOT NULL, "
                + COL_USER_BASE_CURRENCY + " TEXT NOT NULL"
                + ");");

        db.execSQL("CREATE TABLE " + TABLE_MONTHLY_BUDGETS + " ("
                + COL_BUDGET_ID + " INTEGER PRIMARY KEY AUTOINCREMENT, "
                + COL_BUDGET_USER_ID + " INTEGER NOT NULL, "
                + COL_BUDGET_MONTH_YEAR + " TEXT NOT NULL, "
                + COL_BUDGET_TOTAL_AMOUNT + " REAL NOT NULL, "
                + "UNIQUE(" + COL_BUDGET_USER_ID + ", " + COL_BUDGET_MONTH_YEAR + "), "
                + "FOREIGN KEY(" + COL_BUDGET_USER_ID + ") REFERENCES " + TABLE_USERS + "(" + COL_USER_ID + ") ON DELETE CASCADE"
                + ");");

        db.execSQL("CREATE TABLE " + TABLE_EXPENSES + " ("
                + COL_EXPENSE_ID + " INTEGER PRIMARY KEY AUTOINCREMENT, "
                + COL_EXPENSE_USER_ID + " INTEGER NOT NULL, "
                + COL_EXPENSE_TITLE + " TEXT NOT NULL, "
                + COL_EXPENSE_AMOUNT_ORIGINAL + " REAL NOT NULL, "
                + COL_EXPENSE_CURRENCY_CODE + " TEXT NOT NULL, "
                + COL_EXPENSE_AMOUNT_CONVERTED + " REAL NOT NULL, "
                + COL_EXPENSE_CATEGORY + " TEXT NOT NULL, "
                + COL_EXPENSE_DESCRIPTION + " TEXT, "
                + COL_EXPENSE_IMAGE_URI + " TEXT, "
                + COL_EXPENSE_DATE_TIMESTAMP + " INTEGER NOT NULL, "
                + COL_EXPENSE_IS_RECURRING + " INTEGER NOT NULL DEFAULT 0, "
                + "FOREIGN KEY(" + COL_EXPENSE_USER_ID + ") REFERENCES " + TABLE_USERS + "(" + COL_USER_ID + ") ON DELETE CASCADE"
                + ");");

        db.execSQL("CREATE TABLE " + TABLE_RECURRING_EXPENSES + " ("
                + COL_RECURRING_ID + " INTEGER PRIMARY KEY AUTOINCREMENT, "
                + COL_RECURRING_USER_ID + " INTEGER NOT NULL, "
                + COL_RECURRING_TITLE + " TEXT NOT NULL, "
                + COL_RECURRING_AMOUNT_ORIGINAL + " REAL NOT NULL, "
                + COL_RECURRING_CURRENCY_CODE + " TEXT NOT NULL, "
                + COL_RECURRING_CATEGORY + " TEXT NOT NULL, "
                + COL_RECURRING_BILLING_DAY + " INTEGER NOT NULL, "
                + COL_RECURRING_ACTIVE + " INTEGER NOT NULL DEFAULT 1, "
                + "FOREIGN KEY(" + COL_RECURRING_USER_ID + ") REFERENCES " + TABLE_USERS + "(" + COL_USER_ID + ") ON DELETE CASCADE"
                + ");");

        db.execSQL("CREATE TABLE " + TABLE_EXCHANGE_RATES + " ("
                + COL_RATE_CURRENCY_CODE + " TEXT PRIMARY KEY, "
                + COL_RATE_TO_BASE + " REAL NOT NULL, "
                + COL_RATE_LAST_UPDATED + " INTEGER NOT NULL"
                + ");");

        createCategoriesTable(db);
    }

    private void createCategoriesTable(SQLiteDatabase db) {
        db.execSQL("CREATE TABLE IF NOT EXISTS " + TABLE_CATEGORIES + " ("
                + COL_CATEGORY_ID + " INTEGER PRIMARY KEY AUTOINCREMENT, "
                + COL_CATEGORY_USER_ID + " INTEGER NOT NULL, "
                + COL_CATEGORY_NAME + " TEXT NOT NULL, "
                + COL_CATEGORY_COLOR_HEX + " TEXT NOT NULL, "
                + COL_CATEGORY_EMOJI + " TEXT NOT NULL DEFAULT '📌', "
                + "UNIQUE(" + COL_CATEGORY_USER_ID + ", " + COL_CATEGORY_NAME + "), "
                + "FOREIGN KEY(" + COL_CATEGORY_USER_ID + ") REFERENCES " + TABLE_USERS + "(" + COL_USER_ID + ") ON DELETE CASCADE"
                + ");");
    }

    @Override
    public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) {
        if (oldVersion < 2) {
            createCategoriesTable(db);
        } else if (oldVersion < 3) {
            db.execSQL("ALTER TABLE " + TABLE_CATEGORIES
                    + " ADD COLUMN " + COL_CATEGORY_EMOJI + " TEXT NOT NULL DEFAULT '📌'");
            String[][] defaults = {
                    {"Vivienda", "🏠"},
                    {"Alimentación", "🍔"},
                    {"Transporte", "🚗"},
                    {"Suscripciones", "📺"},
                    {"Ocio", "🎮"},
                    {"Salud", "💊"},
                    {"Otros", "📦"}
            };
            for (String[] pair : defaults) {
                ContentValues cv = new ContentValues();
                cv.put(COL_CATEGORY_EMOJI, pair[1]);
                db.update(TABLE_CATEGORIES, cv, COL_CATEGORY_NAME + " = ?", new String[]{pair[0]});
            }
        }
    }

    // ==================== USERS ====================

    public long insertUser(User user) {
        SQLiteDatabase db = getWritableDatabase();
        ContentValues values = new ContentValues();
        values.put(COL_USER_NAME, user.getName());
        values.put(COL_USER_EMAIL, user.getEmail().trim().toLowerCase());
        values.put(COL_USER_PASSWORD_HASH, user.getPasswordHash());
        values.put(COL_USER_BASE_CURRENCY, user.getBaseCurrency());
        return db.insert(TABLE_USERS, null, values);
    }

    public User getUserByEmail(String email) {
        SQLiteDatabase db = getReadableDatabase();
        try (Cursor cursor = db.query(TABLE_USERS, null,
                COL_USER_EMAIL + " = ?", new String[]{email.trim().toLowerCase()},
                null, null, null)) {
            if (cursor.moveToFirst()) {
                return mapUser(cursor);
            }
            return null;
        }
    }

    public User getUserById(long userId) {
        SQLiteDatabase db = getReadableDatabase();
        try (Cursor cursor = db.query(TABLE_USERS, null,
                COL_USER_ID + " = ?", new String[]{String.valueOf(userId)},
                null, null, null)) {
            if (cursor.moveToFirst()) {
                return mapUser(cursor);
            }
            return null;
        }
    }

    public User authenticateUser(String email, String passwordHash) {
        SQLiteDatabase db = getReadableDatabase();
        try (Cursor cursor = db.query(TABLE_USERS, null,
                COL_USER_EMAIL + " = ? AND " + COL_USER_PASSWORD_HASH + " = ?",
                new String[]{email.trim().toLowerCase(), passwordHash},
                null, null, null)) {
            if (cursor.moveToFirst()) {
                return mapUser(cursor);
            }
            return null;
        }
    }

    public int updateUserBaseCurrency(long userId, String baseCurrency) {
        SQLiteDatabase db = getWritableDatabase();
        ContentValues values = new ContentValues();
        values.put(COL_USER_BASE_CURRENCY, baseCurrency);
        return db.update(TABLE_USERS, values, COL_USER_ID + " = ?",
                new String[]{String.valueOf(userId)});
    }

    private User mapUser(Cursor cursor) {
        return new User(
                cursor.getLong(cursor.getColumnIndexOrThrow(COL_USER_ID)),
                cursor.getString(cursor.getColumnIndexOrThrow(COL_USER_NAME)),
                cursor.getString(cursor.getColumnIndexOrThrow(COL_USER_EMAIL)),
                cursor.getString(cursor.getColumnIndexOrThrow(COL_USER_PASSWORD_HASH)),
                cursor.getString(cursor.getColumnIndexOrThrow(COL_USER_BASE_CURRENCY))
        );
    }

    // ==================== MONTHLY BUDGETS ====================

    public long upsertMonthlyBudget(long userId, String monthYear, double totalAmount) {
        SQLiteDatabase db = getWritableDatabase();
        ContentValues values = new ContentValues();
        values.put(COL_BUDGET_USER_ID, userId);
        values.put(COL_BUDGET_MONTH_YEAR, monthYear);
        values.put(COL_BUDGET_TOTAL_AMOUNT, totalAmount);

        MonthlyBudget existing = getMonthlyBudget(userId, monthYear);
        if (existing != null) {
            db.update(TABLE_MONTHLY_BUDGETS, values,
                    COL_BUDGET_ID + " = ?", new String[]{String.valueOf(existing.getId())});
            return existing.getId();
        } else {
            return db.insert(TABLE_MONTHLY_BUDGETS, null, values);
        }
    }

    public MonthlyBudget getMonthlyBudget(long userId, String monthYear) {
        SQLiteDatabase db = getReadableDatabase();
        try (Cursor cursor = db.query(TABLE_MONTHLY_BUDGETS, null,
                COL_BUDGET_USER_ID + " = ? AND " + COL_BUDGET_MONTH_YEAR + " = ?",
                new String[]{String.valueOf(userId), monthYear},
                null, null, null)) {
            if (cursor.moveToFirst()) {
                return new MonthlyBudget(
                        cursor.getLong(cursor.getColumnIndexOrThrow(COL_BUDGET_ID)),
                        cursor.getLong(cursor.getColumnIndexOrThrow(COL_BUDGET_USER_ID)),
                        cursor.getString(cursor.getColumnIndexOrThrow(COL_BUDGET_MONTH_YEAR)),
                        cursor.getDouble(cursor.getColumnIndexOrThrow(COL_BUDGET_TOTAL_AMOUNT))
                );
            }
            return null;
        }
    }

    // ==================== EXPENSES ====================

    public long insertExpense(Expense expense) {
        SQLiteDatabase db = getWritableDatabase();
        ContentValues values = buildExpenseContentValues(expense);
        return db.insert(TABLE_EXPENSES, null, values);
    }

    public int updateExpense(Expense expense) {
        SQLiteDatabase db = getWritableDatabase();
        ContentValues values = buildExpenseContentValues(expense);
        return db.update(TABLE_EXPENSES, values, COL_EXPENSE_ID + " = ?",
                new String[]{String.valueOf(expense.getId())});
    }

    public int deleteExpense(long expenseId) {
        SQLiteDatabase db = getWritableDatabase();
        return db.delete(TABLE_EXPENSES, COL_EXPENSE_ID + " = ?",
                new String[]{String.valueOf(expenseId)});
    }

    public Expense getExpenseById(long expenseId) {
        SQLiteDatabase db = getReadableDatabase();
        try (Cursor cursor = db.query(TABLE_EXPENSES, null,
                COL_EXPENSE_ID + " = ?", new String[]{String.valueOf(expenseId)},
                null, null, null)) {
            if (cursor.moveToFirst()) {
                return mapExpense(cursor);
            }
            return null;
        }
    }

    public List<Expense> getExpensesByUser(long userId) {
        List<Expense> list = new ArrayList<>();
        SQLiteDatabase db = getReadableDatabase();
        try (Cursor cursor = db.query(TABLE_EXPENSES, null,
                COL_EXPENSE_USER_ID + " = ?", new String[]{String.valueOf(userId)},
                null, null, COL_EXPENSE_DATE_TIMESTAMP + " DESC")) {
            while (cursor.moveToNext()) {
                list.add(mapExpense(cursor));
            }
        }
        return list;
    }

    public List<Expense> getExpensesByUserInRange(long userId, long startMillis, long endMillis) {
        List<Expense> list = new ArrayList<>();
        SQLiteDatabase db = getReadableDatabase();
        try (Cursor cursor = db.query(TABLE_EXPENSES, null,
                COL_EXPENSE_USER_ID + " = ? AND " + COL_EXPENSE_DATE_TIMESTAMP + " >= ? AND "
                        + COL_EXPENSE_DATE_TIMESTAMP + " < ?",
                new String[]{String.valueOf(userId), String.valueOf(startMillis), String.valueOf(endMillis)},
                null, null, COL_EXPENSE_DATE_TIMESTAMP + " DESC")) {
            while (cursor.moveToNext()) {
                list.add(mapExpense(cursor));
            }
        }
        return list;
    }

    public boolean hasRecurringExpenseAppliedInRange(long userId, String title, long startMillis, long endMillis) {
        SQLiteDatabase db = getReadableDatabase();
        String sql = "SELECT COUNT(*) FROM " + TABLE_EXPENSES
                + " WHERE " + COL_EXPENSE_USER_ID + " = ? AND "
                + COL_EXPENSE_TITLE + " = ? AND "
                + COL_EXPENSE_IS_RECURRING + " = 1 AND "
                + COL_EXPENSE_DATE_TIMESTAMP + " >= ? AND "
                + COL_EXPENSE_DATE_TIMESTAMP + " < ?";
        try (Cursor cursor = db.rawQuery(sql, new String[]{
                String.valueOf(userId), title, String.valueOf(startMillis), String.valueOf(endMillis)})) {
            if (cursor.moveToFirst()) {
                return cursor.getInt(0) > 0;
            }
            return false;
        }
    }

    public double getTotalSpentInRange(long userId, long startMillis, long endMillis) {
        SQLiteDatabase db = getReadableDatabase();
        String sql = "SELECT COALESCE(SUM(" + COL_EXPENSE_AMOUNT_CONVERTED + "), 0) FROM " + TABLE_EXPENSES
                + " WHERE " + COL_EXPENSE_USER_ID + " = ? AND "
                + COL_EXPENSE_DATE_TIMESTAMP + " >= ? AND "
                + COL_EXPENSE_DATE_TIMESTAMP + " < ?";
        try (Cursor cursor = db.rawQuery(sql, new String[]{
                String.valueOf(userId), String.valueOf(startMillis), String.valueOf(endMillis)})) {
            if (cursor.moveToFirst()) {
                return cursor.getDouble(0);
            }
            return 0.0;
        }
    }

    // ==================== AGGREGATIONS FOR CHARTS ====================

    public List<ChartAggregate> getSpentByCategory(long userId, long startMillis, long endMillis) {
        String sql = "SELECT " + COL_EXPENSE_CATEGORY + " AS label, SUM(" + COL_EXPENSE_AMOUNT_CONVERTED + ") AS total "
                + "FROM " + TABLE_EXPENSES
                + " WHERE " + COL_EXPENSE_USER_ID + " = ? AND "
                + COL_EXPENSE_DATE_TIMESTAMP + " >= ? AND " + COL_EXPENSE_DATE_TIMESTAMP + " < ? "
                + "GROUP BY " + COL_EXPENSE_CATEGORY
                + " ORDER BY total DESC";
        return runAggregateQuery(sql, userId, startMillis, endMillis);
    }

    public List<ChartAggregate> getSpentByDate(long userId, long startMillis, long endMillis) {
        String sql = "SELECT strftime('%d/%m', " + COL_EXPENSE_DATE_TIMESTAMP + " / 1000, 'unixepoch', 'localtime') AS label, "
                + "SUM(" + COL_EXPENSE_AMOUNT_CONVERTED + ") AS total "
                + "FROM " + TABLE_EXPENSES
                + " WHERE " + COL_EXPENSE_USER_ID + " = ? AND "
                + COL_EXPENSE_DATE_TIMESTAMP + " >= ? AND " + COL_EXPENSE_DATE_TIMESTAMP + " < ? "
                + "GROUP BY date(" + COL_EXPENSE_DATE_TIMESTAMP + " / 1000, 'unixepoch', 'localtime') "
                + "ORDER BY " + COL_EXPENSE_DATE_TIMESTAMP + " ASC";
        return runAggregateQuery(sql, userId, startMillis, endMillis);
    }

    public List<ChartAggregate> getSpentByCurrency(long userId, long startMillis, long endMillis) {
        String sql = "SELECT " + COL_EXPENSE_CURRENCY_CODE + " AS label, SUM(" + COL_EXPENSE_AMOUNT_CONVERTED + ") AS total "
                + "FROM " + TABLE_EXPENSES
                + " WHERE " + COL_EXPENSE_USER_ID + " = ? AND "
                + COL_EXPENSE_DATE_TIMESTAMP + " >= ? AND " + COL_EXPENSE_DATE_TIMESTAMP + " < ? "
                + "GROUP BY " + COL_EXPENSE_CURRENCY_CODE
                + " ORDER BY total DESC";
        return runAggregateQuery(sql, userId, startMillis, endMillis);
    }

    private List<ChartAggregate> runAggregateQuery(String sql, long userId, long startMillis, long endMillis) {
        List<ChartAggregate> results = new ArrayList<>();
        SQLiteDatabase db = getReadableDatabase();
        try (Cursor cursor = db.rawQuery(sql, new String[]{
                String.valueOf(userId), String.valueOf(startMillis), String.valueOf(endMillis)})) {
            while (cursor.moveToNext()) {
                String label = cursor.getString(0);
                double total = cursor.getDouble(1);
                if (label != null) {
                    results.add(new ChartAggregate(label, total));
                }
            }
        }
        return results;
    }

    private ContentValues buildExpenseContentValues(Expense expense) {
        ContentValues values = new ContentValues();
        values.put(COL_EXPENSE_USER_ID, expense.getUserId());
        values.put(COL_EXPENSE_TITLE, expense.getTitle());
        values.put(COL_EXPENSE_AMOUNT_ORIGINAL, expense.getAmountOriginal());
        values.put(COL_EXPENSE_CURRENCY_CODE, expense.getCurrencyCode());
        values.put(COL_EXPENSE_AMOUNT_CONVERTED, expense.getAmountConverted());
        values.put(COL_EXPENSE_CATEGORY, expense.getCategory());
        values.put(COL_EXPENSE_DESCRIPTION, expense.getDescription());
        values.put(COL_EXPENSE_IMAGE_URI, expense.getImageUri());
        values.put(COL_EXPENSE_DATE_TIMESTAMP, expense.getDateTimestamp());
        values.put(COL_EXPENSE_IS_RECURRING, expense.isRecurring() ? 1 : 0);
        return values;
    }

    private Expense mapExpense(Cursor cursor) {
        return new Expense(
                cursor.getLong(cursor.getColumnIndexOrThrow(COL_EXPENSE_ID)),
                cursor.getLong(cursor.getColumnIndexOrThrow(COL_EXPENSE_USER_ID)),
                cursor.getString(cursor.getColumnIndexOrThrow(COL_EXPENSE_TITLE)),
                cursor.getDouble(cursor.getColumnIndexOrThrow(COL_EXPENSE_AMOUNT_ORIGINAL)),
                cursor.getString(cursor.getColumnIndexOrThrow(COL_EXPENSE_CURRENCY_CODE)),
                cursor.getDouble(cursor.getColumnIndexOrThrow(COL_EXPENSE_AMOUNT_CONVERTED)),
                cursor.getString(cursor.getColumnIndexOrThrow(COL_EXPENSE_CATEGORY)),
                cursor.getString(cursor.getColumnIndexOrThrow(COL_EXPENSE_DESCRIPTION)),
                cursor.getString(cursor.getColumnIndexOrThrow(COL_EXPENSE_IMAGE_URI)),
                cursor.getLong(cursor.getColumnIndexOrThrow(COL_EXPENSE_DATE_TIMESTAMP)),
                cursor.getInt(cursor.getColumnIndexOrThrow(COL_EXPENSE_IS_RECURRING)) == 1
        );
    }

    // ==================== RECURRING EXPENSES ====================

    public long insertRecurringExpense(RecurringExpense item) {
        SQLiteDatabase db = getWritableDatabase();
        ContentValues values = buildRecurringContentValues(item);
        return db.insert(TABLE_RECURRING_EXPENSES, null, values);
    }

    public int updateRecurringExpense(RecurringExpense item) {
        SQLiteDatabase db = getWritableDatabase();
        ContentValues values = buildRecurringContentValues(item);
        return db.update(TABLE_RECURRING_EXPENSES, values, COL_RECURRING_ID + " = ?",
                new String[]{String.valueOf(item.getId())});
    }

    public int deleteRecurringExpense(long id) {
        SQLiteDatabase db = getWritableDatabase();
        return db.delete(TABLE_RECURRING_EXPENSES, COL_RECURRING_ID + " = ?",
                new String[]{String.valueOf(id)});
    }

    public List<RecurringExpense> getRecurringExpensesByUser(long userId) {
        return queryRecurringExpenses(userId, false);
    }

    public List<RecurringExpense> getActiveRecurringExpensesByUser(long userId) {
        return queryRecurringExpenses(userId, true);
    }

    private List<RecurringExpense> queryRecurringExpenses(long userId, boolean onlyActive) {
        List<RecurringExpense> list = new ArrayList<>();
        SQLiteDatabase db = getReadableDatabase();
        String selection = onlyActive
                ? COL_RECURRING_USER_ID + " = ? AND " + COL_RECURRING_ACTIVE + " = 1"
                : COL_RECURRING_USER_ID + " = ?";
        try (Cursor cursor = db.query(TABLE_RECURRING_EXPENSES, null,
                selection, new String[]{String.valueOf(userId)},
                null, null, COL_RECURRING_BILLING_DAY + " ASC")) {
            while (cursor.moveToNext()) {
                list.add(new RecurringExpense(
                        cursor.getLong(cursor.getColumnIndexOrThrow(COL_RECURRING_ID)),
                        cursor.getLong(cursor.getColumnIndexOrThrow(COL_RECURRING_USER_ID)),
                        cursor.getString(cursor.getColumnIndexOrThrow(COL_RECURRING_TITLE)),
                        cursor.getDouble(cursor.getColumnIndexOrThrow(COL_RECURRING_AMOUNT_ORIGINAL)),
                        cursor.getString(cursor.getColumnIndexOrThrow(COL_RECURRING_CURRENCY_CODE)),
                        cursor.getString(cursor.getColumnIndexOrThrow(COL_RECURRING_CATEGORY)),
                        cursor.getInt(cursor.getColumnIndexOrThrow(COL_RECURRING_BILLING_DAY)),
                        cursor.getInt(cursor.getColumnIndexOrThrow(COL_RECURRING_ACTIVE)) == 1
                ));
            }
        }
        return list;
    }

    private ContentValues buildRecurringContentValues(RecurringExpense item) {
        ContentValues values = new ContentValues();
        values.put(COL_RECURRING_USER_ID, item.getUserId());
        values.put(COL_RECURRING_TITLE, item.getTitle());
        values.put(COL_RECURRING_AMOUNT_ORIGINAL, item.getAmountOriginal());
        values.put(COL_RECURRING_CURRENCY_CODE, item.getCurrencyCode());
        values.put(COL_RECURRING_CATEGORY, item.getCategory());
        values.put(COL_RECURRING_BILLING_DAY, item.getBillingDay());
        values.put(COL_RECURRING_ACTIVE, item.isActive() ? 1 : 0);
        return values;
    }

    // ==================== EXCHANGE RATES ====================

    public void upsertExchangeRate(String currencyCode, double rateToBase, long lastUpdated) {
        SQLiteDatabase db = getWritableDatabase();
        ContentValues values = new ContentValues();
        values.put(COL_RATE_CURRENCY_CODE, currencyCode.toUpperCase());
        values.put(COL_RATE_TO_BASE, rateToBase);
        values.put(COL_RATE_LAST_UPDATED, lastUpdated);
        db.insertWithOnConflict(TABLE_EXCHANGE_RATES, null, values, SQLiteDatabase.CONFLICT_REPLACE);
    }

    /**
     * Guarda múltiples tasas en una transacción.
     * Cada entrada representa el multiplicador para convertir de currencyCode -> moneda base.
     */
    public void upsertExchangeRates(Map<String, Double> ratesToBase, long lastUpdated) {
        SQLiteDatabase db = getWritableDatabase();
        db.beginTransaction();
        try {
            for (Map.Entry<String, Double> entry : ratesToBase.entrySet()) {
                ContentValues values = new ContentValues();
                values.put(COL_RATE_CURRENCY_CODE, entry.getKey().toUpperCase());
                values.put(COL_RATE_TO_BASE, entry.getValue());
                values.put(COL_RATE_LAST_UPDATED, lastUpdated);
                db.insertWithOnConflict(TABLE_EXCHANGE_RATES, null, values, SQLiteDatabase.CONFLICT_REPLACE);
            }
            db.setTransactionSuccessful();
        } finally {
            db.endTransaction();
        }
    }

    public ExchangeRate getExchangeRate(String currencyCode) {
        SQLiteDatabase db = getReadableDatabase();
        try (Cursor cursor = db.query(TABLE_EXCHANGE_RATES, null,
                COL_RATE_CURRENCY_CODE + " = ?", new String[]{currencyCode.toUpperCase()},
                null, null, null)) {
            if (cursor.moveToFirst()) {
                return new ExchangeRate(
                        cursor.getString(cursor.getColumnIndexOrThrow(COL_RATE_CURRENCY_CODE)),
                        cursor.getDouble(cursor.getColumnIndexOrThrow(COL_RATE_TO_BASE)),
                        cursor.getLong(cursor.getColumnIndexOrThrow(COL_RATE_LAST_UPDATED))
                );
            }
            return null;
        }
    }

    public List<ExchangeRate> getAllExchangeRates() {
        List<ExchangeRate> list = new ArrayList<>();
        SQLiteDatabase db = getReadableDatabase();
        try (Cursor cursor = db.query(TABLE_EXCHANGE_RATES, null,
                null, null, null, null, COL_RATE_CURRENCY_CODE + " ASC")) {
            while (cursor.moveToNext()) {
                list.add(new ExchangeRate(
                        cursor.getString(cursor.getColumnIndexOrThrow(COL_RATE_CURRENCY_CODE)),
                        cursor.getDouble(cursor.getColumnIndexOrThrow(COL_RATE_TO_BASE)),
                        cursor.getLong(cursor.getColumnIndexOrThrow(COL_RATE_LAST_UPDATED))
                ));
            }
        }
        return list;
    }

    public void clearExchangeRates() {
        SQLiteDatabase db = getWritableDatabase();
        db.delete(TABLE_EXCHANGE_RATES, null, null);
    }

    // ==================== CATEGORIES ====================

    public long insertCategory(long userId, String name, String colorHex, String emoji) {
        SQLiteDatabase db = getWritableDatabase();
        ContentValues values = new ContentValues();
        values.put(COL_CATEGORY_USER_ID, userId);
        values.put(COL_CATEGORY_NAME, name.trim());
        values.put(COL_CATEGORY_COLOR_HEX, colorHex);
        values.put(COL_CATEGORY_EMOJI, emoji != null ? emoji : "📌");
        return db.insertWithOnConflict(TABLE_CATEGORIES, null, values, SQLiteDatabase.CONFLICT_IGNORE);
    }

    public int deleteCategory(long categoryId) {
        SQLiteDatabase db = getWritableDatabase();
        return db.delete(TABLE_CATEGORIES, COL_CATEGORY_ID + " = ?",
                new String[]{String.valueOf(categoryId)});
    }

    public List<Category> getCategoriesByUser(long userId) {
        List<Category> list = new ArrayList<>();
        SQLiteDatabase db = getReadableDatabase();
        try (Cursor cursor = db.query(TABLE_CATEGORIES, null,
                COL_CATEGORY_USER_ID + " = ?", new String[]{String.valueOf(userId)},
                null, null, COL_CATEGORY_ID + " ASC")) {
            while (cursor.moveToNext()) {
                list.add(new Category(
                        cursor.getLong(cursor.getColumnIndexOrThrow(COL_CATEGORY_ID)),
                        cursor.getLong(cursor.getColumnIndexOrThrow(COL_CATEGORY_USER_ID)),
                        cursor.getString(cursor.getColumnIndexOrThrow(COL_CATEGORY_NAME)),
                        cursor.getString(cursor.getColumnIndexOrThrow(COL_CATEGORY_COLOR_HEX)),
                        cursor.getString(cursor.getColumnIndexOrThrow(COL_CATEGORY_EMOJI))
                ));
            }
        }
        return list;
    }
}
