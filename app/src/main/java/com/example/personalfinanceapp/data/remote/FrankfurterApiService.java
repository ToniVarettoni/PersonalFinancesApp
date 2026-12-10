package com.example.personalfinanceapp.data.remote;

import retrofit2.Call;
import retrofit2.http.GET;
import retrofit2.http.Query;

/**
 * Servicio Retrofit para consumir Frankfurter API (https://api.frankfurter.app/).
 */
public interface FrankfurterApiService {

    @GET("latest")
    Call<FrankfurterResponse> getLatestRates(@Query("from") String baseCurrency);
}
