package com.example.personalfinanceapp.util;

import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Utilidades para divisas, códigos de bandera (flagcdn.com) y categorías de gasto.
 */
public final class CurrencyUtils {

    public static final List<String> SUPPORTED_CURRENCIES = Collections.unmodifiableList(Arrays.asList(
            "EUR", "USD", "GBP", "MXN", "JPY", "CAD", "CHF", "BRL", "AUD", "CNY"
    ));

    public static final List<String> EXPENSE_CATEGORIES = Collections.unmodifiableList(Arrays.asList(
            "Vivienda", "Alimentación", "Transporte", "Suscripciones", "Ocio", "Salud", "Otros"
    ));

    private static final Map<String, String> CURRENCY_TO_COUNTRY = new HashMap<>();
    private static final Map<String, String> CATEGORY_COLORS = new HashMap<>();

    static {
        CURRENCY_TO_COUNTRY.put("USD", "us");
        CURRENCY_TO_COUNTRY.put("EUR", "eu");
        CURRENCY_TO_COUNTRY.put("GBP", "gb");
        CURRENCY_TO_COUNTRY.put("MXN", "mx");
        CURRENCY_TO_COUNTRY.put("JPY", "jp");
        CURRENCY_TO_COUNTRY.put("CAD", "ca");
        CURRENCY_TO_COUNTRY.put("CHF", "ch");
        CURRENCY_TO_COUNTRY.put("BRL", "br");
        CURRENCY_TO_COUNTRY.put("AUD", "au");
        CURRENCY_TO_COUNTRY.put("CNY", "cn");
        CURRENCY_TO_COUNTRY.put("COP", "co");
        CURRENCY_TO_COUNTRY.put("ARS", "ar");

        CATEGORY_COLORS.put("Vivienda", "#FF5722");
        CATEGORY_COLORS.put("Alimentación", "#2196F3");
        CATEGORY_COLORS.put("Transporte", "#FFC107");
        CATEGORY_COLORS.put("Suscripciones", "#9C27B0");
        CATEGORY_COLORS.put("Ocio", "#00BCD4");
        CATEGORY_COLORS.put("Salud", "#E91E63");
        CATEGORY_COLORS.put("Otros", "#607D8B");
    }

    private CurrencyUtils() {
    }

    public static String getFlagCountryCode(String currencyCode) {
        if (currencyCode == null) {
            return "un";
        }
        String code = CURRENCY_TO_COUNTRY.get(currencyCode.toUpperCase(Locale.ROOT));
        return code != null ? code : "un";
    }

    public static String getFlagUrl(String currencyCode) {
        return "https://flagcdn.com/w80/" + getFlagCountryCode(currencyCode) + ".png";
    }

    public static String formatAmount(double amount, String currencyCode) {
        return String.format(Locale.US, "%.2f %s", amount,
                currencyCode != null ? currencyCode.toUpperCase(Locale.ROOT) : "");
    }

    public static String getCategoryColor(String category) {
        if (category == null) {
            return "#607D8B";
        }
        String color = CATEGORY_COLORS.get(category);
        return color != null ? color : "#607D8B";
    }
}
