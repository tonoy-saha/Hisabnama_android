package com.khata.ledger;

import android.content.Context;
import android.content.DialogInterface;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.inputmethod.EditorInfo;
import android.view.inputmethod.InputMethodManager;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.Spinner;
import android.widget.TextView;

import androidx.activity.EdgeToEdge;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import org.json.JSONArray;
import org.json.JSONObject;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;

import okhttp3.ResponseBody;
import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class WeatherActivity extends AppCompatActivity {
    private static final String PREFS = "khata_weather";
    private static final String CURRENT_FIELDS = "temperature_2m,apparent_temperature,relative_humidity_2m,precipitation,weather_code,wind_speed_10m";
    private static final String DAILY_FIELDS = "weather_code,temperature_2m_max,temperature_2m_min,precipitation_probability_max";

    // same order as the weatherCities array in strings.xml: {latitude, longitude}
    private static final double[][] CITY_COORDS = {
            {23.8103, 90.4125},
            {22.3569, 91.7832},
            {22.8456, 89.5403},
            {24.3745, 88.6042},
            {24.8949, 91.8687},
            {22.7010, 90.3535},
            {25.7439, 89.2752},
            {24.7471, 90.4203},
            {23.4607, 91.1809},
            {21.4272, 92.0058},
    };

    private Spinner spCity;
    private EditText etSearch;
    private TextView tvStatus, tvPlace, tvTemp, tvCondition, tvHint;
    private LinearLayout currentCard, currentRows, forecastCard, forecastRows;

    private int requestId = 0;
    private String loadedKey = "";
    private boolean customActive = false;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_weather);
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });

        spCity = findViewById(R.id.spCity);
        etSearch = findViewById(R.id.etSearch);
        tvStatus = findViewById(R.id.tvStatus);
        tvPlace = findViewById(R.id.tvPlace);
        tvTemp = findViewById(R.id.tvTemp);
        tvCondition = findViewById(R.id.tvCondition);
        tvHint = findViewById(R.id.tvHint);
        currentCard = findViewById(R.id.currentCard);
        currentRows = findViewById(R.id.currentRows);
        forecastCard = findViewById(R.id.forecastCard);
        forecastRows = findViewById(R.id.forecastRows);
        Button btnSearch = findViewById(R.id.btnSearch);

        findViewById(R.id.btnBack).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                finish();
            }
        });

        // first item is the searched place, the rest are the cities from strings.xml
        final String[] cities = getResources().getStringArray(R.array.weatherCities);
        List<String> items = new ArrayList<>();
        items.add(getString(R.string.weatherCustomItem));
        for (String c : cities) items.add(c);
        Util.setItems(this, spCity, items);

        final SharedPreferences prefs = getSharedPreferences(PREFS, MODE_PRIVATE);
        boolean custom = prefs.getBoolean("custom", false);
        int idx = Math.max(0, Math.min(prefs.getInt("idx", 0), CITY_COORDS.length - 1));

        spCity.setSelection(custom ? 0 : idx + 1);
        Util.onSelect(spCity, new Cb<Integer>() {
            @Override
            public void on(Integer pos) {
                if (pos <= 0 || pos > CITY_COORDS.length) return;
                int i = pos - 1;
                prefs.edit().putBoolean("custom", false).putInt("idx", i).apply();
                customActive = false;
                fetchWeather("c" + i, cities[i], CITY_COORDS[i][0], CITY_COORDS[i][1], false);
            }
        });

        btnSearch.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                searchPlace();
            }
        });
        etSearch.setOnEditorActionListener((v, actionId, event) -> {
            if (actionId == EditorInfo.IME_ACTION_SEARCH) {
                searchPlace();
                return true;
            }
            return false;
        });
        tvStatus.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                reload();
            }
        });

        if (custom && prefs.contains("clat")) {
            customActive = true;
            fetchWeather("custom", prefs.getString("clabel", ""),
                    Double.longBitsToDouble(prefs.getLong("clat", 0)),
                    Double.longBitsToDouble(prefs.getLong("clon", 0)), false);
        } else {
            fetchWeather("c" + idx, cities[idx], CITY_COORDS[idx][0], CITY_COORDS[idx][1], false);
        }
    }

    private boolean dead() {
        return isFinishing() || isDestroyed();
    }

    // tapping the error message tries the same place again
    private void reload() {
        SharedPreferences prefs = getSharedPreferences(PREFS, MODE_PRIVATE);
        String[] cities = getResources().getStringArray(R.array.weatherCities);
        if (customActive && prefs.contains("clat")) {
            fetchWeather("custom", prefs.getString("clabel", ""),
                    Double.longBitsToDouble(prefs.getLong("clat", 0)),
                    Double.longBitsToDouble(prefs.getLong("clon", 0)), true);
        } else {
            int idx = Math.max(0, Math.min(prefs.getInt("idx", 0), CITY_COORDS.length - 1));
            fetchWeather("c" + idx, cities[idx], CITY_COORDS[idx][0], CITY_COORDS[idx][1], true);
        }
    }

    private void searchPlace() {
        String query = etSearch.getText().toString().trim();
        if (query.isEmpty()) {
            Util.toast(this, getString(R.string.weatherEnterPlace));
            return;
        }
        InputMethodManager imm = (InputMethodManager) getSystemService(Context.INPUT_METHOD_SERVICE);
        if (imm != null) imm.hideSoftInputFromWindow(etSearch.getWindowToken(), 0);
        tvStatus.setText(R.string.weatherSearching);
        tvStatus.setVisibility(View.VISIBLE);
        fetchPlaces(query);
    }

    private void fetchPlaces(String query) {
        ApiService apiService = ApiClient.getClient().create(ApiService.class);
        Call<ResponseBody> call = apiService.searchPlaces(query, 5, "en");
        call.enqueue(new Callback<ResponseBody>() {
            @Override
            public void onResponse(@NonNull Call<ResponseBody> call, @NonNull Response<ResponseBody> response) {
                if (dead()) return;
                if (response.isSuccessful() && response.body() != null) {
                    try (ResponseBody responseBody = response.body()) {
                        String responseString = responseBody.string();
                        JSONObject plObject = new JSONObject(responseString);
                        JSONArray plArray = plObject.optJSONArray("results");
                        List<Place> places = new ArrayList<>();
                        if (plArray != null) {
                            for (int i = 0; i < plArray.length(); i++) {
                                JSONObject placeObject = plArray.getJSONObject(i);
                                String name = placeObject.optString("name");
                                String region = placeObject.optString("admin1");
                                String country = placeObject.optString("country");
                                double latitude = placeObject.getDouble("latitude");
                                double longitude = placeObject.getDouble("longitude");

                                Place place = new Place(name, region, country, latitude, longitude);
                                places.add(place);
                            }
                        }
                        showPlaces(places);
                        return;
                    } catch (Exception e) {
                        Log.e("WeatherActivity", "Error parsing JSON", e);
                    }
                }
                showError();
            }

            @Override
            public void onFailure(@NonNull Call<ResponseBody> call, @NonNull Throwable t) {
                Log.e("WeatherActivity", "Network call failed", t);
                if (dead()) return;
                showError();
            }
        });
    }

    private void showPlaces(final List<Place> places) {
        if (places.isEmpty()) {
            tvStatus.setText(R.string.weatherNoResults);
        } else if (places.size() == 1) {
            pickPlace(places.get(0));
        } else {
            String[] labels = new String[places.size()];
            for (int i = 0; i < labels.length; i++) {
                labels[i] = places.get(i).getLabel();
            }
            new AlertDialog.Builder(WeatherActivity.this)
                    .setTitle(R.string.weatherPickPlace)
                    .setItems(labels, new DialogInterface.OnClickListener() {
                        @Override
                        public void onClick(DialogInterface dialog, int which) {
                            pickPlace(places.get(which));
                        }
                    })
                    .setNegativeButton(R.string.cancel, null)
                    .show();
            tvStatus.setVisibility(View.GONE);
        }
    }

    private void pickPlace(Place place) {
        getSharedPreferences(PREFS, MODE_PRIVATE).edit()
                .putBoolean("custom", true)
                .putString("clabel", place.getLabel())
                .putLong("clat", Double.doubleToLongBits(place.getLatitude()))
                .putLong("clon", Double.doubleToLongBits(place.getLongitude()))
                .apply();
        customActive = true;
        spCity.setSelection(0);
        fetchWeather("custom:" + place.getLatitude() + "," + place.getLongitude(),
                place.getLabel(), place.getLatitude(), place.getLongitude(), true);
    }

    private void fetchWeather(String key, final String label, double latitude, double longitude, boolean force) {
        if (!force && key.equals(loadedKey)) return;
        loadedKey = key;
        final int myRequest = ++requestId;
        tvStatus.setText(R.string.weatherLoading);
        tvStatus.setVisibility(View.VISIBLE);
        currentCard.setVisibility(View.GONE);
        tvHint.setVisibility(View.GONE);
        forecastCard.setVisibility(View.GONE);

        ApiService apiService = ApiClient.getClient().create(ApiService.class);
        Call<ResponseBody> call = apiService.getForecast(latitude, longitude, CURRENT_FIELDS, DAILY_FIELDS, 7, "auto");
        call.enqueue(new Callback<ResponseBody>() {
            @Override
            public void onResponse(@NonNull Call<ResponseBody> call, @NonNull Response<ResponseBody> response) {
                if (dead() || myRequest != requestId) return;
                if (response.isSuccessful() && response.body() != null) {
                    try (ResponseBody responseBody = response.body()) {
                        String responseString = responseBody.string();
                        JSONObject wtObject = new JSONObject(responseString);

                        JSONObject current = wtObject.getJSONObject("current");
                        double temperature = current.getDouble("temperature_2m");
                        double feelsLike = current.optDouble("apparent_temperature", temperature);
                        double humidity = current.optDouble("relative_humidity_2m", 0);
                        double rain = current.optDouble("precipitation", 0);
                        double wind = current.optDouble("wind_speed_10m", 0);
                        int code = current.optInt("weather_code", -1);
                        Weather weather = new Weather(temperature, feelsLike, humidity, rain, wind, code);

                        JSONObject daily = wtObject.getJSONObject("daily");
                        JSONArray time = daily.getJSONArray("time");
                        JSONArray dayCode = daily.getJSONArray("weather_code");
                        JSONArray max = daily.getJSONArray("temperature_2m_max");
                        JSONArray min = daily.getJSONArray("temperature_2m_min");
                        JSONArray chance = daily.optJSONArray("precipitation_probability_max");
                        List<ForecastDay> days = new ArrayList<>();
                        for (int i = 0; i < time.length(); i++) {
                            String date = time.getString(i);
                            double rainChance = chance != null ? chance.optDouble(i, 0) : 0;

                            ForecastDay day = new ForecastDay(date, dayCode.optInt(i, -1), min.optDouble(i, 0), max.optDouble(i, 0), rainChance);
                            days.add(day);
                        }
                        showWeather(label, weather, days);
                        return;
                    } catch (Exception e) {
                        Log.e("WeatherActivity", "Error parsing JSON", e);
                    }
                }
                loadedKey = "";
                showError();
            }

            @Override
            public void onFailure(@NonNull Call<ResponseBody> call, @NonNull Throwable t) {
                Log.e("WeatherActivity", "Network call failed", t);
                if (dead() || myRequest != requestId) return;
                loadedKey = "";
                showError();
            }
        });
    }

    private void showError() {
        tvStatus.setText(R.string.weatherUnavailable);
        tvStatus.setVisibility(View.VISIBLE);
    }

    private void showWeather(String label, Weather weather, List<ForecastDay> days) {
        tvStatus.setVisibility(View.GONE);
        LayoutInflater inflater = getLayoutInflater();
        int ink = ContextCompat.getColor(this, R.color.textPrimary);

        tvPlace.setText(label);
        tvTemp.setText(Math.round(weather.getTemperature()) + "°C");
        tvCondition.setText(weatherText(weather.getCode()));
        currentRows.removeAllViews();
        Util.addKv(inflater, currentRows, getString(R.string.weatherFeelsLike), Math.round(weather.getFeelsLike()) + "°C", ink);
        Util.addKv(inflater, currentRows, getString(R.string.weatherHumidity), Math.round(weather.getHumidity()) + "%", ink);
        Util.addKv(inflater, currentRows, getString(R.string.weatherWind), Math.round(weather.getWind()) + " km/h", ink);
        Util.addKv(inflater, currentRows, getString(R.string.weatherRainNow), String.format(Locale.US, "%.1f mm", weather.getRain()), ink);
        currentCard.setVisibility(View.VISIBLE);

        SimpleDateFormat inFormat = new SimpleDateFormat("yyyy-MM-dd", Locale.US);
        SimpleDateFormat outFormat = new SimpleDateFormat("EEE, d MMM", Locale.ENGLISH);
        int faded = ContextCompat.getColor(this, R.color.textSecondary);
        double maxRain = 0;
        forecastRows.removeAllViews();
        for (int i = 0; i < days.size(); i++) {
            ForecastDay day = days.get(i);
            String dayName;
            if (i == 0) {
                dayName = getString(R.string.weatherToday);
            } else {
                try {
                    Date parsed = inFormat.parse(day.getDate());
                    dayName = parsed != null ? outFormat.format(parsed) : day.getDate();
                } catch (Exception e) {
                    dayName = day.getDate();
                }
            }
            Util.addKv(inflater, forecastRows, dayName + " · " + getString(weatherText(day.getCode())),
                    Math.round(day.getMin()) + "°/" + Math.round(day.getMax()) + "° · " + Math.round(day.getRainChance()) + "%", faded);
            if (i < 3) maxRain = Math.max(maxRain, day.getRainChance());
        }
        forecastCard.setVisibility(days.isEmpty() ? View.GONE : View.VISIBLE);

        // one practical line for the shop: rain coming or a very hot day
        if (maxRain >= 60) {
            tvHint.setText(R.string.weatherHintRain);
            tvHint.setVisibility(View.VISIBLE);
        } else if (!days.isEmpty() && days.get(0).getMax() >= 35) {
            tvHint.setText(R.string.weatherHintHeat);
            tvHint.setVisibility(View.VISIBLE);
        } else {
            tvHint.setVisibility(View.GONE);
        }
    }

    // weather code from Open-Meteo -> text in strings.xml
    private int weatherText(int code) {
        switch (code) {
            case 0: return R.string.wCodeClear;
            case 1: return R.string.wCodeMainlyClear;
            case 2: return R.string.wCodePartlyCloudy;
            case 3: return R.string.wCodeOvercast;
            case 45:
            case 48: return R.string.wCodeFog;
            case 51:
            case 53:
            case 55:
            case 56:
            case 57: return R.string.wCodeDrizzle;
            case 61:
            case 63:
            case 66: return R.string.wCodeRain;
            case 65:
            case 67:
            case 82: return R.string.wCodeHeavyRain;
            case 71:
            case 73:
            case 75:
            case 77:
            case 85:
            case 86: return R.string.wCodeSnow;
            case 80:
            case 81: return R.string.wCodeRainShowers;
            case 95:
            case 96:
            case 99: return R.string.wCodeThunderstorm;
            default: return R.string.wCodeUnknown;
        }
    }
}
