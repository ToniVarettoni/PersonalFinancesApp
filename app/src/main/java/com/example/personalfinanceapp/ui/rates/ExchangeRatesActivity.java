package com.example.personalfinanceapp.ui.rates;

import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.AdapterView;
import android.widget.BaseAdapter;
import android.widget.ImageView;
import android.widget.ListView;
import android.widget.ProgressBar;
import android.widget.Spinner;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;

import com.bumptech.glide.Glide;
import com.example.personalfinanceapp.R;
import com.example.personalfinanceapp.data.local.FinanceRepository;
import com.example.personalfinanceapp.data.local.SessionManager;
import com.example.personalfinanceapp.data.model.ExchangeRate;
import com.example.personalfinanceapp.data.remote.FrankfurterResponse;
import com.example.personalfinanceapp.data.remote.RetrofitClient;
import com.example.personalfinanceapp.util.CurrencySpinnerAdapter;
import com.example.personalfinanceapp.util.CurrencyUtils;
import com.google.android.material.appbar.MaterialToolbar;
import com.google.android.material.textfield.TextInputEditText;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

/**
 * Pantalla dedicada de Tasas de Cambio con el mismo diseño que el modal original,
 * sin botón de actualización manual: actualiza automáticamente al entrar y a las 00:00.
 */
public class ExchangeRatesActivity extends AppCompatActivity {

    private FinanceRepository repository;
    private SessionManager sessionManager;

    private TextView tvSubtitle;
    private TextView tvEmpty;
    private ListView lvRates;
    private TextInputEditText etAmount;
    private Spinner spFromCurrency;
    private ProgressBar pbLoading;
    private ExchangeRateAdapter adapter;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_exchange_rates);

        repository = new FinanceRepository(this);
        sessionManager = new SessionManager(this);

        MaterialToolbar toolbar = findViewById(R.id.toolbarExchangeRates);
        toolbar.setNavigationOnClickListener(v -> finish());

        tvSubtitle = findViewById(R.id.tvRatesScreenSubtitle);
        tvEmpty = findViewById(R.id.tvRatesEmpty);
        lvRates = findViewById(R.id.lvExchangeRates);
        etAmount = findViewById(R.id.etRateAmount);
        spFromCurrency = findViewById(R.id.spFromCurrency);
        pbLoading = findViewById(R.id.pbRatesLoading);

        String baseCurrency = sessionManager.getBaseCurrency();
        tvSubtitle.setText(getString(R.string.rates_dialog_subtitle, baseCurrency));

        setupCurrencySpinner(baseCurrency);
        setupInputListeners();
        loadRatesList();
    }

    @Override
    protected void onResume() {
        super.onResume();
        refreshRatesAutomatically();
    }

    private void refreshRatesAutomatically() {
        String baseCurrency = sessionManager.getBaseCurrency().toUpperCase(Locale.ROOT);
        pbLoading.setVisibility(View.VISIBLE);

        RetrofitClient.getFrankfurterService()
                .getLatestRates(baseCurrency)
                .enqueue(new Callback<FrankfurterResponse>() {
                    @Override
                    public void onResponse(@NonNull Call<FrankfurterResponse> call,
                                           @NonNull Response<FrankfurterResponse> response) {
                        pbLoading.setVisibility(View.GONE);
                        if (response.isSuccessful() && response.body() != null
                                && response.body().getRates() != null) {
                            Map<String, Double> ratesToBase = new HashMap<>();
                            ratesToBase.put(baseCurrency, 1.0);
                            for (Map.Entry<String, Double> entry : response.body().getRates().entrySet()) {
                                Double rateFromBase = entry.getValue();
                                if (rateFromBase != null && rateFromBase > 0) {
                                    ratesToBase.put(entry.getKey().toUpperCase(Locale.ROOT), 1.0 / rateFromBase);
                                }
                            }
                            long now = System.currentTimeMillis();
                            repository.saveExchangeRates(ratesToBase, now);
                            updateSubtitleWithTimestamp(baseCurrency, now);
                            loadRatesList();
                        }
                    }

                    @Override
                    public void onFailure(@NonNull Call<FrankfurterResponse> call, @NonNull Throwable t) {
                        pbLoading.setVisibility(View.GONE);
                    }
                });
    }

    private void updateSubtitleWithTimestamp(String baseCurrency, long timestamp) {
        String formattedTime = new SimpleDateFormat("dd/MM HH:mm", Locale.getDefault())
                .format(new Date(timestamp));
        tvSubtitle.setText(getString(R.string.rates_dialog_subtitle, baseCurrency)
                + " • " + getString(R.string.rates_screen_updated_at, formattedTime));
    }

    private void setupCurrencySpinner(String baseCurrency) {
        CurrencySpinnerAdapter spinnerAdapter = new CurrencySpinnerAdapter(this, CurrencyUtils.SUPPORTED_CURRENCIES);
        spFromCurrency.setAdapter(spinnerAdapter);

        int defaultIndex = CurrencyUtils.SUPPORTED_CURRENCIES.indexOf(baseCurrency);
        if (defaultIndex >= 0) {
            spFromCurrency.setSelection(defaultIndex);
        }

        spFromCurrency.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                if (adapter != null) {
                    adapter.notifyDataSetChanged();
                }
            }

            @Override
            public void onNothingSelected(AdapterView<?> parent) {
            }
        });
    }

    private void setupInputListeners() {
        etAmount.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {
            }

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                if (adapter != null) {
                    adapter.notifyDataSetChanged();
                }
            }

            @Override
            public void afterTextChanged(Editable s) {
            }
        });
    }

    private void loadRatesList() {
        String baseCurrency = sessionManager.getBaseCurrency();
        List<String> currencyCodes = CurrencyUtils.SUPPORTED_CURRENCIES;

        if (currencyCodes.isEmpty()) {
            tvEmpty.setVisibility(View.VISIBLE);
            lvRates.setVisibility(View.GONE);
        } else {
            tvEmpty.setVisibility(View.GONE);
            lvRates.setVisibility(View.VISIBLE);
            adapter = new ExchangeRateAdapter(currencyCodes, baseCurrency);
            lvRates.setAdapter(adapter);
        }
    }

    private double parseInputAmount() {
        if (etAmount == null || etAmount.getText() == null) {
            return 1.0;
        }
        String raw = etAmount.getText().toString().trim();
        if (raw.isEmpty()) {
            return 1.0;
        }
        try {
            return Double.parseDouble(raw);
        } catch (NumberFormatException e) {
            return 1.0;
        }
    }

    private class ExchangeRateAdapter extends BaseAdapter {
        private final List<String> currencyCodes;
        private final String baseCurrency;

        public ExchangeRateAdapter(List<String> currencyCodes, String baseCurrency) {
            this.currencyCodes = currencyCodes;
            this.baseCurrency = baseCurrency;
        }

        @Override
        public int getCount() {
            return currencyCodes.size();
        }

        @Override
        public String getItem(int position) {
            return currencyCodes.get(position);
        }

        @Override
        public long getItemId(int position) {
            return position;
        }

        @Override
        public View getView(int position, View convertView, ViewGroup parent) {
            if (convertView == null) {
                convertView = LayoutInflater.from(ExchangeRatesActivity.this)
                        .inflate(R.layout.item_exchange_rate, parent, false);
            }

            ImageView ivFlag = convertView.findViewById(R.id.ivRateFlag);
            TextView tvCurrency = convertView.findViewById(R.id.tvRateCurrency);
            TextView tvValue = convertView.findViewById(R.id.tvRateValue);

            String targetCurrency = getItem(position);
            String fromCurrency = (String) spFromCurrency.getSelectedItem();
            if (fromCurrency == null) {
                fromCurrency = baseCurrency;
            }

            double inputAmount = parseInputAmount();
            double convertedValue = calculateConversion(inputAmount, fromCurrency, targetCurrency, baseCurrency);

            tvCurrency.setText(targetCurrency);
            if (convertedValue >= 0) {
                tvValue.setText(getString(R.string.rates_dialog_result_format, convertedValue, targetCurrency));
            } else {
                tvValue.setText(R.string.rates_dialog_no_rate);
            }

            Glide.with(ExchangeRatesActivity.this)
                    .load(CurrencyUtils.getFlagUrl(targetCurrency))
                    .placeholder(android.R.drawable.ic_menu_mapmode)
                    .error(android.R.drawable.ic_menu_mapmode)
                    .into(ivFlag);

            return convertView;
        }

        private double calculateConversion(double amount, String fromCurrency, String targetCurrency, String baseCurrency) {
            if (amount <= 0) {
                return 0.0;
            }
            if (fromCurrency.equalsIgnoreCase(targetCurrency)) {
                return amount;
            }

            double amountInBase;
            if (fromCurrency.equalsIgnoreCase(baseCurrency)) {
                amountInBase = amount;
            } else {
                ExchangeRate fromRate = repository.getExchangeRate(fromCurrency);
                if (fromRate != null && fromRate.getRateToBase() > 0) {
                    amountInBase = amount * fromRate.getRateToBase();
                } else {
                    return -1;
                }
            }

            if (targetCurrency.equalsIgnoreCase(baseCurrency)) {
                return amountInBase;
            } else {
                ExchangeRate targetRate = repository.getExchangeRate(targetCurrency);
                if (targetRate != null && targetRate.getRateToBase() > 0) {
                    return amountInBase / targetRate.getRateToBase();
                } else {
                    return -1;
                }
            }
        }
    }
}
