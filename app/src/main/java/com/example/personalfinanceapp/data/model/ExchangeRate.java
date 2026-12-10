package com.example.personalfinanceapp.data.model;

/**
 * Representa una tasa de cambio almacenada en caché respecto a la moneda base del usuario.
 */
public class ExchangeRate {
    private String currencyCode;
    private double rateToBase;
    private long lastUpdated;

    public ExchangeRate() {
    }

    public ExchangeRate(String currencyCode, double rateToBase, long lastUpdated) {
        this.currencyCode = currencyCode;
        this.rateToBase = rateToBase;
        this.lastUpdated = lastUpdated;
    }

    public String getCurrencyCode() {
        return currencyCode;
    }

    public void setCurrencyCode(String currencyCode) {
        this.currencyCode = currencyCode;
    }

    public double getRateToBase() {
        return rateToBase;
    }

    public void setRateToBase(double rateToBase) {
        this.rateToBase = rateToBase;
    }

    public long getLastUpdated() {
        return lastUpdated;
    }

    public void setLastUpdated(long lastUpdated) {
        this.lastUpdated = lastUpdated;
    }
}
