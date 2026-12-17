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
            "EUR", "USD", "GBP", "MXN", "JPY", "CAD", "CHF", "BRL", "AUD", "CNY",
            "COP", "ARS", "CLP", "PEN", "SEK", "NOK", "DKK", "PLN", "CZK", "HUF",
            "TRY", "INR", "IDR", "KRW", "SGD", "HKD", "NZD", "THB", "ZAR", "ILS",
            "PHP", "MYR", "RON", "BGN", "ISK"
    ));

    public static final List<String> EXPENSE_CATEGORIES = Collections.unmodifiableList(Arrays.asList(
            "Vivienda", "Alimentación", "Transporte", "Suscripciones", "Ocio", "Salud", "Otros"
    ));

    public static final List<String> EMOJI_CHOICES = Collections.unmodifiableList(Arrays.asList(
            "🏠", "🍔", "🚗", "📺", "🎮", "💊", "📦", "☕",
            "🍕", "🛒", "✈️", "🚌", "🚕", "⚡", "💡", "📱",
            "💻", "🎵", "🎬", "🏋️", "👕", "👟", "📚", "🎓",
            "🐶", "🎁", "💳", "💰", "🍺", "🏖️", "💼", "🔧"
    ));

    private static final Map<String, String> CURRENCY_TO_COUNTRY = new HashMap<>();
    private static final Map<String, String> CATEGORY_COLORS = new HashMap<>();
    private static final Map<String, String> CATEGORY_EMOJIS = new HashMap<>();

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
        CURRENCY_TO_COUNTRY.put("CLP", "cl");
        CURRENCY_TO_COUNTRY.put("PEN", "pe");
        CURRENCY_TO_COUNTRY.put("SEK", "se");
        CURRENCY_TO_COUNTRY.put("NOK", "no");
        CURRENCY_TO_COUNTRY.put("DKK", "dk");
        CURRENCY_TO_COUNTRY.put("PLN", "pl");
        CURRENCY_TO_COUNTRY.put("CZK", "cz");
        CURRENCY_TO_COUNTRY.put("HUF", "hu");
        CURRENCY_TO_COUNTRY.put("TRY", "tr");
        CURRENCY_TO_COUNTRY.put("INR", "in");
        CURRENCY_TO_COUNTRY.put("IDR", "id");
        CURRENCY_TO_COUNTRY.put("KRW", "kr");
        CURRENCY_TO_COUNTRY.put("SGD", "sg");
        CURRENCY_TO_COUNTRY.put("HKD", "hk");
        CURRENCY_TO_COUNTRY.put("NZD", "nz");
        CURRENCY_TO_COUNTRY.put("THB", "th");
        CURRENCY_TO_COUNTRY.put("ZAR", "za");
        CURRENCY_TO_COUNTRY.put("ILS", "il");
        CURRENCY_TO_COUNTRY.put("PHP", "ph");
        CURRENCY_TO_COUNTRY.put("MYR", "my");
        CURRENCY_TO_COUNTRY.put("RON", "ro");
        CURRENCY_TO_COUNTRY.put("BGN", "bg");
        CURRENCY_TO_COUNTRY.put("ISK", "is");

        // Paleta vibrante y equilibrada de alto contraste
        CATEGORY_COLORS.put("Vivienda", "#3B82F6");      // Azul Vivo
        CATEGORY_COLORS.put("Alimentación", "#F59E0B");  // Ámbar / Naranja Vivo
        CATEGORY_COLORS.put("Transporte", "#EC4899");    // Rosa / Magenta
        CATEGORY_COLORS.put("Suscripciones", "#8B5CF6"); // Púrpura Intenso
        CATEGORY_COLORS.put("Ocio", "#06B6D4");          // Cían / Turquesa
        CATEGORY_COLORS.put("Salud", "#EF4444");         // Rojo Coral
        CATEGORY_COLORS.put("Otros", "#6B7280");         // Gris Neutro

        CATEGORY_EMOJIS.put("Vivienda", "🏠");
        CATEGORY_EMOJIS.put("Alimentación", "🍔");
        CATEGORY_EMOJIS.put("Transporte", "🚗");
        CATEGORY_EMOJIS.put("Suscripciones", "📺");
        CATEGORY_EMOJIS.put("Ocio", "🎮");
        CATEGORY_EMOJIS.put("Salud", "💊");
        CATEGORY_EMOJIS.put("Otros", "📦");
    }

    private CurrencyUtils() {
    }

    public static String getFlagCountryCode(String currencyCode) {
        if (currencyCode == null || currencyCode.trim().isEmpty()) {
            return "un";
        }
        String upper = currencyCode.toUpperCase(Locale.ROOT);
        String code = CURRENCY_TO_COUNTRY.get(upper);
        if (code != null) {
            return code;
        }
        if (upper.length() >= 2) {
            return upper.substring(0, 2).toLowerCase(Locale.ROOT);
        }
        return "un";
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
            return "#6B7280";
        }
        String color = CATEGORY_COLORS.get(category);
        return color != null ? color : "#6B7280";
    }

    public static String getCategoryEmoji(String category) {
        if (category == null) {
            return "📦";
        }
        String emoji = CATEGORY_EMOJIS.get(category);
        return emoji != null ? emoji : "📌";
    }
}
