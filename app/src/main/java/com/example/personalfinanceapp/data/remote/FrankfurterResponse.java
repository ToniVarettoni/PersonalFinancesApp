package com.example.personalfinanceapp.data.remote;

import com.google.gson.annotations.SerializedName;

import java.util.Map;

/**
 * Respuesta JSON de Frankfurter API (/latest?from=...).
 */
public class FrankfurterResponse {
    @SerializedName("amount")
    private double amount;

    @SerializedName("base")
    private String base;

    @SerializedName("date")
    private String date;

    @SerializedName("rates")
    private Map<String, Double> rates;

    public double getAmount() {
        return amount;
    }

    public String getBase() {
        return base;
    }

    public String getDate() {
        return date;
    }

    public Map<String, Double> getRates() {
        return rates;
    }
}
