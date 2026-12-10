package com.example.personalfinanceapp.data.model;

/**
 * DTO genérico para resultados agregados de SQLite (por categoría, por fecha o por divisa).
 */
public class ChartAggregate {
    private final String label;
    private final double totalAmount;

    public ChartAggregate(String label, double totalAmount) {
        this.label = label;
        this.totalAmount = totalAmount;
    }

    public String getLabel() {
        return label;
    }

    public double getTotalAmount() {
        return totalAmount;
    }
}
