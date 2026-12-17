package com.example.personalfinanceapp.ui.analytics;

import android.content.Intent;
import android.graphics.Bitmap;
import android.os.Bundle;
import android.widget.ImageView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.example.personalfinanceapp.R;
import com.example.personalfinanceapp.data.local.FinanceRepository;
import com.example.personalfinanceapp.data.local.SessionManager;
import com.example.personalfinanceapp.data.model.ChartAggregate;
import com.example.personalfinanceapp.data.remote.QuickChartRequest;
import com.example.personalfinanceapp.ui.common.BottomNavHelper;
import com.example.personalfinanceapp.util.ChartBuilderHelper;

import java.util.List;
import java.util.Map;

/**
 * Pantalla de estadísticas mensuales con 3 gráficos generados por QuickChart API (POST /chart).
 */
public class AnalyticsActivity extends AppCompatActivity {

    private ImageView ivChartCategory;
    private ImageView ivChartDaily;
    private ImageView ivChartCurrency;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_analytics);

        ivChartCategory = findViewById(R.id.ivChartCategory);
        ivChartDaily = findViewById(R.id.ivChartDaily);
        ivChartCurrency = findViewById(R.id.ivChartCurrency);

        BottomNavHelper.setup(this, BottomNavHelper.Tab.STATS);
    }

    @Override
    protected void onNewIntent(Intent intent) {
        super.onNewIntent(intent);
        setIntent(intent);
    }

    @Override
    protected void onResume() {
        super.onResume();
        BottomNavHelper.setup(this, BottomNavHelper.Tab.STATS);
        loadCharts();
    }

    private void loadCharts() {
        FinanceRepository repository = new FinanceRepository(this);
        SessionManager sessionManager = new SessionManager(this);
        long userId = sessionManager.getUserId();
        String baseCurrency = sessionManager.getBaseCurrency();

        List<ChartAggregate> byCategory = repository.getCurrentMonthSpentByCategory(userId);
        List<ChartAggregate> byDate = repository.getCurrentMonthSpentByDate(userId);
        List<ChartAggregate> byCurrency = repository.getCurrentMonthSpentByCurrency(userId);
        Map<String, String> categoryColors = repository.getCategoryColorMap(userId);

        loadChartIntoImageView(
                ChartBuilderHelper.buildCategoryPieChart(byCategory, categoryColors), ivChartCategory);
        loadChartIntoImageView(
                ChartBuilderHelper.buildDailyEvolutionBarChart(byDate, baseCurrency), ivChartDaily);
        loadChartIntoImageView(
                ChartBuilderHelper.buildCurrencyDistributionChart(byCurrency, baseCurrency), ivChartCurrency);
    }

    private void loadChartIntoImageView(QuickChartRequest request, ImageView target) {
        ChartBuilderHelper.fetchChartBitmap(request, new ChartBuilderHelper.ChartCallback() {
            @Override
            public void onSuccess(Bitmap bitmap) {
                target.setImageBitmap(bitmap);
            }

            @Override
            public void onError(String message) {
                Toast.makeText(AnalyticsActivity.this, message, Toast.LENGTH_SHORT).show();
            }
        });
    }
}
