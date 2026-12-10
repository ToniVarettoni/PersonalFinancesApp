package com.example.personalfinanceapp.data.remote;

import okhttp3.ResponseBody;
import retrofit2.Call;
import retrofit2.http.Body;
import retrofit2.http.POST;

/**
 * Servicio Retrofit para generar gráficos PNG mediante QuickChart API (https://quickchart.io/).
 */
public interface QuickChartApiService {

    @POST("chart")
    Call<ResponseBody> generateChart(@Body QuickChartRequest request);
}
