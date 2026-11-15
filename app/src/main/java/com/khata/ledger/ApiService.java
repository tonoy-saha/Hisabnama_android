package com.khata.ledger;

import okhttp3.ResponseBody;
import retrofit2.Call;
import retrofit2.http.GET;
import retrofit2.http.Query;

public interface ApiService {
    @GET("/v1/forecast")
    Call<ResponseBody> getForecast(@Query("latitude") double latitude,
                                   @Query("longitude") double longitude,
                                   @Query("current") String current,
                                   @Query("daily") String daily,
                                   @Query("forecast_days") int forecastDays,
                                   @Query("timezone") String timezone);

    @GET("https://geocoding-api.open-meteo.com/v1/search")
    Call<ResponseBody> searchPlaces(@Query("name") String name,
                                    @Query("count") int count,
                                    @Query("language") String language);
}
