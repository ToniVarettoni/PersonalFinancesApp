package com.example.personalfinanceapp.worker;

import android.content.Context;

import androidx.annotation.NonNull;
import androidx.work.Constraints;
import androidx.work.ExistingPeriodicWorkPolicy;
import androidx.work.NetworkType;
import androidx.work.OneTimeWorkRequest;
import androidx.work.PeriodicWorkRequest;
import androidx.work.WorkManager;
import androidx.work.Worker;
import androidx.work.WorkerParameters;

import com.example.personalfinanceapp.R;
import com.example.personalfinanceapp.data.local.FinanceRepository;
import com.example.personalfinanceapp.data.local.SessionManager;
import com.example.personalfinanceapp.data.model.MonthlyBudget;
import com.example.personalfinanceapp.data.model.RecurringExpense;
import com.example.personalfinanceapp.data.remote.FrankfurterResponse;
import com.example.personalfinanceapp.data.remote.RetrofitClient;
import com.example.personalfinanceapp.util.CurrencyUtils;
import com.example.personalfinanceapp.util.NotificationHelper;

import java.io.IOException;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.TimeUnit;

import retrofit2.Response;

/**
 * Worker periódico en segundo plano que:
 * 1. Sincroniza tasas de cambio desde Frankfurter API en SQLite.
 * 2. Verifica suscripciones próximas a cobrarse (próximos 2 días).
 * 3. Verifica si el presupuesto disponible cayó por debajo del 20 %.
 */
public class ExchangeRateSyncWorker extends Worker {

    private static final String LEGACY_PERIODIC_WORK_NAME = "exchange_rate_periodic_sync";
    private static final String PERIODIC_WORK_NAME = "exchange_rate_daily_midnight_sync";

    public ExchangeRateSyncWorker(@NonNull Context context, @NonNull WorkerParameters workerParams) {
        super(context, workerParams);
    }

    @NonNull
    @Override
    public Result doWork() {
        Context context = getApplicationContext();
        SessionManager session = new SessionManager(context);
        FinanceRepository repository = new FinanceRepository(context);

        String baseCurrency = session.getBaseCurrency();
        if (baseCurrency == null || baseCurrency.isEmpty()) {
            baseCurrency = "EUR";
        }

        boolean syncOk = syncExchangeRates(repository, baseCurrency);

        long userId = session.getUserId();
        if (userId > 0) {
            checkUpcomingRecurringExpenses(context, repository, userId);
            checkLowBudgetAlert(context, repository, userId, baseCurrency);
        }

        return syncOk ? Result.success() : Result.retry();
    }

    private boolean syncExchangeRates(FinanceRepository repository, String baseCurrency) {
        try {
            Response<FrankfurterResponse> response = RetrofitClient.getFrankfurterService()
                    .getLatestRates(baseCurrency.toUpperCase(Locale.ROOT))
                    .execute();

            if (response.isSuccessful() && response.body() != null && response.body().getRates() != null) {
                Map<String, Double> ratesToBase = new HashMap<>();
                ratesToBase.put(baseCurrency.toUpperCase(Locale.ROOT), 1.0);

                for (Map.Entry<String, Double> entry : response.body().getRates().entrySet()) {
                    Double rateFromBase = entry.getValue();
                    if (rateFromBase != null && rateFromBase > 0) {
                        ratesToBase.put(entry.getKey().toUpperCase(Locale.ROOT), 1.0 / rateFromBase);
                    }
                }
                repository.saveExchangeRates(ratesToBase, System.currentTimeMillis());
                return true;
            }
            return false;
        } catch (IOException e) {
            return false;
        }
    }

    private void checkUpcomingRecurringExpenses(Context context, FinanceRepository repository, long userId) {
        List<RecurringExpense> activeItems = repository.getActiveRecurringExpenses(userId);
        if (activeItems.isEmpty()) {
            return;
        }

        Calendar today = Calendar.getInstance();
        Calendar tomorrow = (Calendar) today.clone();
        tomorrow.add(Calendar.DAY_OF_MONTH, 1);
        Calendar inTwoDays = (Calendar) today.clone();
        inTwoDays.add(Calendar.DAY_OF_MONTH, 2);

        int d0 = today.get(Calendar.DAY_OF_MONTH);
        int d1 = tomorrow.get(Calendar.DAY_OF_MONTH);
        int d2 = inTwoDays.get(Calendar.DAY_OF_MONTH);

        List<String> upcomingTitles = new ArrayList<>();
        for (RecurringExpense item : activeItems) {
            int day = item.getBillingDay();
            if (day == d0 || day == d1 || day == d2) {
                upcomingTitles.add(context.getString(R.string.notification_recurring_item_format, item.getTitle(), day));
            }
        }

        if (!upcomingTitles.isEmpty()) {
            String message = context.getString(R.string.notification_recurring_message, String.join(", ", upcomingTitles));
            NotificationHelper.showAlertNotification(
                    context,
                    NotificationHelper.NOTIFICATION_ID_RECURRING,
                    context.getString(R.string.notification_recurring_title),
                    message
            );
        }
    }

    private void checkLowBudgetAlert(Context context, FinanceRepository repository, long userId, String baseCurrency) {
        String monthYear = FinanceRepository.getCurrentMonthYearKey();
        MonthlyBudget budget = repository.getMonthlyBudget(userId, monthYear);
        if (budget == null || budget.getTotalAmount() <= 0) {
            return;
        }

        double spent = repository.getCurrentMonthSpent(userId);
        double available = budget.getTotalAmount() - spent;
        double threshold = budget.getTotalAmount() * 0.20;

        if (available < threshold) {
            String msg = context.getString(R.string.notification_budget_message, CurrencyUtils.formatAmount(Math.max(0, available), baseCurrency));
            NotificationHelper.showAlertNotification(
                    context,
                    NotificationHelper.NOTIFICATION_ID_BUDGET,
                    context.getString(R.string.notification_budget_title),
                    msg
            );
        }
    }

    public static void schedulePeriodicSync(Context context) {
        WorkManager workManager = WorkManager.getInstance(context.getApplicationContext());
        workManager.cancelUniqueWork(LEGACY_PERIODIC_WORK_NAME);

        Constraints constraints = new Constraints.Builder()
                .setRequiredNetworkType(NetworkType.CONNECTED)
                .build();

        Calendar now = Calendar.getInstance();
        Calendar nextMidnight = (Calendar) now.clone();
        nextMidnight.set(Calendar.HOUR_OF_DAY, 0);
        nextMidnight.set(Calendar.MINUTE, 0);
        nextMidnight.set(Calendar.SECOND, 0);
        nextMidnight.set(Calendar.MILLISECOND, 0);
        nextMidnight.add(Calendar.DAY_OF_MONTH, 1);
        long initialDelayMs = Math.max(0L, nextMidnight.getTimeInMillis() - now.getTimeInMillis());

        PeriodicWorkRequest request = new PeriodicWorkRequest.Builder(
                ExchangeRateSyncWorker.class, 24, TimeUnit.HOURS)
                .setInitialDelay(initialDelayMs, TimeUnit.MILLISECONDS)
                .setConstraints(constraints)
                .build();

        workManager.enqueueUniquePeriodicWork(
                PERIODIC_WORK_NAME,
                ExistingPeriodicWorkPolicy.KEEP,
                request
        );
    }

    public static void triggerImmediateSync(Context context) {
        Constraints constraints = new Constraints.Builder()
                .setRequiredNetworkType(NetworkType.CONNECTED)
                .build();

        OneTimeWorkRequest request = new OneTimeWorkRequest.Builder(ExchangeRateSyncWorker.class)
                .setConstraints(constraints)
                .build();

        WorkManager.getInstance(context.getApplicationContext()).enqueue(request);
    }
}
