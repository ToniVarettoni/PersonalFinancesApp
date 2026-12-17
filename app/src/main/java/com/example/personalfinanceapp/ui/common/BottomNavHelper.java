package com.example.personalfinanceapp.ui.common;

import android.app.Activity;
import android.content.Intent;
import android.content.res.ColorStateList;
import android.view.View;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.core.content.ContextCompat;
import androidx.core.widget.ImageViewCompat;

import com.example.personalfinanceapp.MainActivity;
import com.example.personalfinanceapp.R;
import com.example.personalfinanceapp.ui.analytics.AnalyticsActivity;
import com.example.personalfinanceapp.ui.settings.SettingsActivity;

/**
 * Configura la barra de navegación inferior minimalista con los 3 iconos de Flaticon.
 */
public final class BottomNavHelper {

    public enum Tab {
        HOME,
        STATS,
        SETTINGS
    }

    private BottomNavHelper() {
    }

    public static void setup(Activity activity, Tab activeTab) {
        View tabHome = activity.findViewById(R.id.navTabHome);
        View tabStats = activity.findViewById(R.id.navTabStats);
        View tabSettings = activity.findViewById(R.id.navTabSettings);

        ImageView ivHome = activity.findViewById(R.id.ivNavHome);
        ImageView ivStats = activity.findViewById(R.id.ivNavStats);
        ImageView ivSettings = activity.findViewById(R.id.ivNavSettings);

        TextView tvHome = activity.findViewById(R.id.tvNavHome);
        TextView tvStats = activity.findViewById(R.id.tvNavStats);
        TextView tvSettings = activity.findViewById(R.id.tvNavSettings);

        int activeColor = ContextCompat.getColor(activity, R.color.primary);
        int inactiveColor = ContextCompat.getColor(activity, R.color.nav_inactive);

        styleTab(ivHome, tvHome, activeTab == Tab.HOME ? activeColor : inactiveColor);
        styleTab(ivStats, tvStats, activeTab == Tab.STATS ? activeColor : inactiveColor);
        styleTab(ivSettings, tvSettings, activeTab == Tab.SETTINGS ? activeColor : inactiveColor);

        tabHome.setOnClickListener(v -> {
            if (activeTab != Tab.HOME) {
                navigate(activity, MainActivity.class);
            }
        });

        tabStats.setOnClickListener(v -> {
            if (activeTab != Tab.STATS) {
                navigate(activity, AnalyticsActivity.class);
            }
        });

        tabSettings.setOnClickListener(v -> {
            if (activeTab != Tab.SETTINGS) {
                navigate(activity, SettingsActivity.class);
            }
        });
    }

    private static void styleTab(ImageView icon, TextView label, int color) {
        ImageViewCompat.setImageTintList(icon, ColorStateList.valueOf(color));
        label.setTextColor(color);
    }

    private static void navigate(Activity from, Class<?> target) {
        Intent intent = new Intent(from, target);
        intent.addFlags(Intent.FLAG_ACTIVITY_REORDER_TO_FRONT);
        from.startActivity(intent);
        from.overridePendingTransition(0, 0);
    }
}
