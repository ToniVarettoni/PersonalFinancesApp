package com.example.personalfinanceapp.data.remote;

import com.google.gson.JsonObject;
import com.google.gson.annotations.SerializedName;

/**
 * Cuerpo JSON enviado al endpoint POST https://quickchart.io/chart.
 */
public class QuickChartRequest {
    @SerializedName("width")
    private int width;

    @SerializedName("height")
    private int height;

    @SerializedName("devicePixelRatio")
    private double devicePixelRatio;

    @SerializedName("backgroundColor")
    private String backgroundColor;

    @SerializedName("format")
    private String format;

    @SerializedName("chart")
    private JsonObject chart;

    public QuickChartRequest(int width, int height, JsonObject chart) {
        this.width = width;
        this.height = height;
        this.devicePixelRatio = 2.0;
        this.backgroundColor = "transparent";
        this.format = "png";
        this.chart = chart;
    }

    public int getWidth() {
        return width;
    }

    public int getHeight() {
        return height;
    }

    public double getDevicePixelRatio() {
        return devicePixelRatio;
    }

    public String getBackgroundColor() {
        return backgroundColor;
    }

    public String getFormat() {
        return format;
    }

    public JsonObject getChart() {
        return chart;
    }
}
