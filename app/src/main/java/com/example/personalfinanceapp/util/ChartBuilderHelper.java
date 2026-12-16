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

    public static final String COLOR_AVAILABLE_GREEN = "#10B981";

    public interface ChartCallback {
        void onSuccess(Bitmap bitmap);

        void onError(String message);
    }

    private ChartBuilderHelper() {
    }

    /**
     * Genera el gráfico de anillo (doughnut) del Dashboard optimizado para máxima legibilidad:
     * - Lienzo ajustado (480x360) para que las fuentes resalten grandes en pantallas móviles.
     * - Paleta vibrante y contraste alto (#1E293B para textos).
     * - Leyendas en filas con texto en negrita y viñetas circulares.
     * - Métrica central grande con porcentaje y total gastado.
     */
    public static QuickChartRequest buildBudgetDoughnutChart(
            double availableAmount,
            List<ChartAggregate> spentByCategory,
            String baseCurrency) {

        JsonArray labels = new JsonArray();
        JsonArray data = new JsonArray();
        JsonArray colors = new JsonArray();

        double totalSpent = 0.0;
        if (spentByCategory != null) {
            for (ChartAggregate item : spentByCategory) {
                if (item.getTotalAmount() > 0) {
                    totalSpent += item.getTotalAmount();
                }
            }
        }
        double totalBudget = availableAmount + totalSpent;
        double spentPercentage = totalBudget > 0 ? (totalSpent / totalBudget) * 100.0 : 0.0;

        if (availableAmount > 0) {
            labels.add("Disponible: " + CurrencyUtils.formatAmount(availableAmount, baseCurrency));
            data.add(roundTwoDecimals(availableAmount));
            colors.add(COLOR_AVAILABLE_GREEN);
        }

        if (spentByCategory != null) {
            for (ChartAggregate item : spentByCategory) {
                if (item.getTotalAmount() > 0) {
                    labels.add(item.getLabel() + ": " + CurrencyUtils.formatAmount(item.getTotalAmount(), baseCurrency));
                    data.add(roundTwoDecimals(item.getTotalAmount()));
                    colors.add(CurrencyUtils.getCategoryColor(item.getLabel()));
                }
            }
        }

        if (data.size() == 0) {
            labels.add("Sin presupuesto");
            data.add(1);
            colors.add("#94A3B8");
        }

        JsonObject dataset = new JsonObject();
        dataset.add("data", data);
        dataset.add("backgroundColor", colors);
        dataset.addProperty("borderWidth", 3);
        dataset.addProperty("borderColor", "#FFFFFF");

        JsonArray datasets = new JsonArray();
        datasets.add(dataset);

        JsonObject chartData = new JsonObject();
        chartData.add("labels", labels);
        chartData.add("datasets", datasets);

        // Leyendas inferiores en filas con texto grande, oscuro (#1E293B) y en negrita
        JsonObject legendLabels = new JsonObject();
        legendLabels.addProperty("usePointStyle", true);
        legendLabels.addProperty("padding", 14);
        legendLabels.addProperty("fontSize", 16);
        legendLabels.addProperty("fontStyle", "bold");
        legendLabels.addProperty("fontColor", "#1E293B");

        JsonObject legend = new JsonObject();
        legend.addProperty("position", "bottom");
        legend.add("labels", legendLabels);

        // Métrica central grande y clara en el anillo
        JsonObject centerLabelTop = new JsonObject();
        centerLabelTop.addProperty("text", String.format(Locale.US, "%.0f%% GASTADO", spentPercentage));
        centerLabelTop.addProperty("fontColor", "#0F172A");
        centerLabelTop.addProperty("fontSize", "22");
        centerLabelTop.addProperty("fontStyle", "bold");

        JsonObject centerLabelBottom = new JsonObject();
        centerLabelBottom.addProperty("text", CurrencyUtils.formatAmount(totalSpent, baseCurrency));
        centerLabelBottom.addProperty("fontColor", "#EF4444");
        centerLabelBottom.addProperty("fontSize", "16");
        centerLabelBottom.addProperty("fontStyle", "bold");

        JsonArray labelsArray = new JsonArray();
        labelsArray.add(centerLabelTop);
        labelsArray.add(centerLabelBottom);

        JsonObject doughnutLabel = new JsonObject();
        doughnutLabel.add("labels", labelsArray);

        JsonObject plugins = new JsonObject();
        plugins.add("doughnutlabel", doughnutLabel);

        JsonObject options = new JsonObject();
        options.addProperty("cutoutPercentage", 65);
        options.add("legend", legend);
        options.add("plugins", plugins);

        JsonObject chart = new JsonObject();
        chart.addProperty("type", "doughnut");
        chart.add("data", chartData);
        chart.add("options", options);

        return new QuickChartRequest(480, 360, chart);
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
            colors.add("#94A3B8");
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

        JsonObject legendLabels = new JsonObject();
        legendLabels.addProperty("usePointStyle", true);
        legendLabels.addProperty("padding", 14);
        legendLabels.addProperty("fontSize", 15);
        legendLabels.addProperty("fontStyle", "bold");
        legendLabels.addProperty("fontColor", "#1E293B");

        JsonObject legend = new JsonObject();
        legend.addProperty("position", "bottom");
        legend.add("labels", legendLabels);

        JsonObject options = new JsonObject();
        options.add("legend", legend);

        JsonObject chart = new JsonObject();
        chart.addProperty("type", "pie");
        chart.add("data", chartData);
        chart.add("options", options);

        return new QuickChartRequest(480, 340, chart);
    }

    /**
     * Gráfico de barras para evolución de gastos por fecha del mes.
     */
    public static QuickChartRequest buildDailyEvolutionBarChart(
            List<ChartAggregate> items, String baseCurrency) {
        return buildSimpleBarChart(
                items,
                "Gasto diario (" + baseCurrency + ")",
                "#2563EB",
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
                "#0D9488",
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
        ticks.addProperty("fontSize", 14);
        ticks.addProperty("fontStyle", "bold");
        ticks.addProperty("fontColor", "#1E293B");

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

        return new QuickChartRequest(480, 340, chart);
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
