package com.example.personalfinanceapp.util;

import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.os.Handler;
import android.os.Looper;

import androidx.annotation.NonNull;

import com.example.personalfinanceapp.data.model.ChartAggregate;
import com.example.personalfinanceapp.data.remote.QuickChartRequest;
import com.example.personalfinanceapp.data.remote.RetrofitClient;
import com.google.gson.JsonArray;
import com.google.gson.JsonObject;

import java.io.IOException;
import java.util.List;
import java.util.Locale;

import okhttp3.ResponseBody;
import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

/**
 * Construye configuraciones JSON de Chart.js y descarga las imágenes PNG desde QuickChart API.
 */
public final class ChartBuilderHelper {

    public static final String COLOR_AVAILABLE_GREEN = "#4CAF50";

    public interface ChartCallback {
        void onSuccess(Bitmap bitmap);

        void onError(String message);
    }

    private ChartBuilderHelper() {
    }

    /**
     * Genera el gráfico de anillo (doughnut) del Dashboard:
     * - Dinero disponible estrictamente en verde (#4CAF50).
     * - Dinero gastado dividido por categoría con su color distintivo.
     */
    public static QuickChartRequest buildBudgetDoughnutChart(
            double availableAmount,
            List<ChartAggregate> spentByCategory,
            String baseCurrency) {

        JsonArray labels = new JsonArray();
        JsonArray data = new JsonArray();
        JsonArray colors = new JsonArray();

        if (availableAmount > 0) {
            labels.add("Disponible (" + String.format(Locale.US, "%.0f %s", availableAmount, baseCurrency) + ")");
            data.add(roundTwoDecimals(availableAmount));
            colors.add(COLOR_AVAILABLE_GREEN);
        }

        if (spentByCategory != null) {
            for (ChartAggregate item : spentByCategory) {
                if (item.getTotalAmount() > 0) {
                    labels.add(item.getLabel());
                    data.add(roundTwoDecimals(item.getTotalAmount()));
                    colors.add(CurrencyUtils.getCategoryColor(item.getLabel()));
                }
            }
        }

        if (data.size() == 0) {
            labels.add("Sin datos");
            data.add(1);
            colors.add("#CFD8DC");
        }

        JsonObject dataset = new JsonObject();
        dataset.add("data", data);
        dataset.add("backgroundColor", colors);
        dataset.addProperty("borderWidth", 2);
        dataset.addProperty("borderColor", "#FFFFFF");

        JsonArray datasets = new JsonArray();
        datasets.add(dataset);

        JsonObject chartData = new JsonObject();
        chartData.add("labels", labels);
        chartData.add("datasets", datasets);

        JsonObject legend = new JsonObject();
        legend.addProperty("position", "bottom");

        JsonObject options = new JsonObject();
        options.addProperty("cutoutPercentage", 62);
        options.add("legend", legend);

        JsonObject chart = new JsonObject();
        chart.addProperty("type", "doughnut");
        chart.add("data", chartData);
        chart.add("options", options);

        return new QuickChartRequest(600, 420, chart);
    }

    /**
     * Gráfico de pastel (pie) para gasto por categoría.
     */
    public static QuickChartRequest buildCategoryPieChart(List<ChartAggregate> items) {
        JsonArray labels = new JsonArray();
        JsonArray data = new JsonArray();
        JsonArray colors = new JsonArray();

        if (items != null && !items.isEmpty()) {
            for (ChartAggregate item : items) {
                labels.add(item.getLabel());
                data.add(roundTwoDecimals(item.getTotalAmount()));
                colors.add(CurrencyUtils.getCategoryColor(item.getLabel()));
            }
        } else {
            labels.add("Sin gastos");
            data.add(1);
            colors.add("#CFD8DC");
        }

        JsonObject dataset = new JsonObject();
        dataset.add("data", data);
        dataset.add("backgroundColor", colors);

        JsonArray datasets = new JsonArray();
        datasets.add(dataset);

        JsonObject chartData = new JsonObject();
        chartData.add("labels", labels);
        chartData.add("datasets", datasets);

        JsonObject legend = new JsonObject();
        legend.addProperty("position", "right");

        JsonObject options = new JsonObject();
        options.add("legend", legend);

        JsonObject chart = new JsonObject();
        chart.addProperty("type", "pie");
        chart.add("data", chartData);
        chart.add("options", options);

        return new QuickChartRequest(650, 380, chart);
    }

    /**
     * Gráfico de barras para evolución de gastos por fecha del mes.
     */
    public static QuickChartRequest buildDailyEvolutionBarChart(
            List<ChartAggregate> items, String baseCurrency) {
        return buildSimpleBarChart(
                items,
                "Gasto diario (" + baseCurrency + ")",
                "#1976D2",
                "Sin gastos este mes");
    }

    /**
     * Gráfico de barras para distribución de gasto por divisa.
     */
    public static QuickChartRequest buildCurrencyDistributionChart(
            List<ChartAggregate> items, String baseCurrency) {
        return buildSimpleBarChart(
                items,
                "Total en " + baseCurrency,
                "#00897B",
                "Sin datos de divisas");
    }

    private static QuickChartRequest buildSimpleBarChart(
            List<ChartAggregate> items,
            String datasetLabel,
            String barColor,
            String emptyLabel) {

        JsonArray labels = new JsonArray();
        JsonArray data = new JsonArray();

        if (items != null && !items.isEmpty()) {
            for (ChartAggregate item : items) {
                labels.add(item.getLabel());
                data.add(roundTwoDecimals(item.getTotalAmount()));
            }
        } else {
            labels.add(emptyLabel);
            data.add(0);
        }

        JsonObject dataset = new JsonObject();
        dataset.addProperty("label", datasetLabel);
        dataset.add("data", data);
        dataset.addProperty("backgroundColor", barColor);

        JsonArray datasets = new JsonArray();
        datasets.add(dataset);

        JsonObject chartData = new JsonObject();
        chartData.add("labels", labels);
        chartData.add("datasets", datasets);

        JsonObject ticks = new JsonObject();
        ticks.addProperty("beginAtZero", true);
        JsonObject yAxis = new JsonObject();
        yAxis.add("ticks", ticks);
        JsonArray yAxes = new JsonArray();
        yAxes.add(yAxis);

        JsonObject scales = new JsonObject();
        scales.add("yAxes", yAxes);

        JsonObject options = new JsonObject();
        options.add("scales", scales);

        JsonObject chart = new JsonObject();
        chart.addProperty("type", "bar");
        chart.add("data", chartData);
        chart.add("options", options);

        return new QuickChartRequest(650, 380, chart);
    }

    /**
     * Ejecuta la petición POST /chart a QuickChart y decodifica los bytes PNG a Bitmap.
     */
    public static void fetchChartBitmap(QuickChartRequest request, ChartCallback callback) {
        Handler mainHandler = new Handler(Looper.getMainLooper());
        RetrofitClient.getQuickChartService().generateChart(request).enqueue(new Callback<ResponseBody>() {
            @Override
            public void onResponse(@NonNull Call<ResponseBody> call, @NonNull Response<ResponseBody> response) {
                if (response.isSuccessful() && response.body() != null) {
                    try {
                        byte[] bytes = response.body().bytes();
                        Bitmap bitmap = BitmapFactory.decodeByteArray(bytes, 0, bytes.length);
                        if (bitmap != null) {
                            mainHandler.post(() -> callback.onSuccess(bitmap));
                        } else {
                            mainHandler.post(() -> callback.onError("No se pudo decodificar el gráfico PNG."));
                        }
                    } catch (IOException e) {
                        mainHandler.post(() -> callback.onError("Error leyendo respuesta: " + e.getMessage()));
                    }
                } else {
                    mainHandler.post(() -> callback.onError("Error HTTP QuickChart: " + response.code()));
                }
            }

            @Override
            public void onFailure(@NonNull Call<ResponseBody> call, @NonNull Throwable t) {
                mainHandler.post(() -> callback.onError("Fallo de red QuickChart: " + t.getMessage()));
            }
        });
    }

    private static double roundTwoDecimals(double value) {
        return Math.round(value * 100.0) / 100.0;
    }
}
