package com.example.personalfinanceapp.data.remote;

import retrofit2.Retrofit;
import retrofit2.converter.gson.GsonConverterFactory;

/**
 * Proveedor singleton de clientes Retrofit para Frankfurter API y QuickChart API.
 */
public final class RetrofitClient {

    private static final String FRANKFURTER_BASE_URL = "https://api.frankfurter.app/";
    private static final String QUICKCHART_BASE_URL = "https://quickchart.io/";

    private static volatile FrankfurterApiService frankfurterService;
    private static volatile QuickChartApiService quickChartService;

    private RetrofitClient() {
    }

    public static FrankfurterApiService getFrankfurterService() {
        if (frankfurterService == null) {
            synchronized (RetrofitClient.class) {
                if (frankfurterService == null) {
                    Retrofit retrofit = new Retrofit.Builder()
                            .baseUrl(FRANKFURTER_BASE_URL)
                            .addConverterFactory(GsonConverterFactory.create())
                            .build();
                    frankfurterService = retrofit.create(FrankfurterApiService.class);
                }
            }
        }
        return frankfurterService;
    }

    public static QuickChartApiService getQuickChartService() {
        if (quickChartService == null) {
            synchronized (RetrofitClient.class) {
                if (quickChartService == null) {
                    Retrofit retrofit = new Retrofit.Builder()
                            .baseUrl(QUICKCHART_BASE_URL)
                            .addConverterFactory(GsonConverterFactory.create())
                            .build();
                    quickChartService = retrofit.create(QuickChartApiService.class);
                }
            }
        }
        return quickChartService;
    }
}
