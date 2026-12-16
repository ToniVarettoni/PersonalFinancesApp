package com.example.personalfinanceapp.ui.rates;

import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.AdapterView;
import android.widget.BaseAdapter;
import android.widget.ImageView;
import android.widget.ListView;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.DialogFragment;

import com.bumptech.glide.Glide;
import com.example.personalfinanceapp.R;
import com.example.personalfinanceapp.data.local.FinanceRepository;
import com.example.personalfinanceapp.data.local.SessionManager;
import com.example.personalfinanceapp.data.model.ExchangeRate;
import com.example.personalfinanceapp.util.CurrencySpinnerAdapter;
import com.example.personalfinanceapp.util.CurrencyUtils;
import com.example.personalfinanceapp.worker.ExchangeRateSyncWorker;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.textfield.TextInputEditText;

import java.util.List;

/**
 * DialogFragment interactivo para calcular conversiones en tiempo real entre cualquier par de divisas
 * usando las tasas sincronizadas desde Frankfurter API.
 */
public class ExchangeRatesDialogFragment extends DialogFragment {

    private FinanceRepository repository;
    private SessionManager sessionManager;

    private ListView lvRates;
    private TextView tvEmpty;
    private TextInputEditText etAmount;
    private Spinner spFromCurrency;
    private ExchangeRateAdapter adapter;

    public static ExchangeRatesDialogFragment newInstance() {
        return new ExchangeRatesDialogFragment();
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.dialog_exchange_rates, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        repository = new FinanceRepository(requireContext());
        sessionManager = new SessionManager(requireContext());

        TextView tvSubtitle = view.findViewById(R.id.tvRatesDialogSubtitle);
        tvEmpty = view.findViewById(R.id.tvRatesEmpty);
        lvRates = view.findViewById(R.id.lvExchangeRates);
        etAmount = view.findViewById(R.id.etRateAmount);
        spFromCurrency = view.findViewById(R.id.spFromCurrency);

        MaterialButton btnSync = view.findViewById(R.id.btnSyncRatesDialog);
        MaterialButton btnClose = view.findViewById(R.id.btnCloseRatesDialog);

        String baseCurrency = sessionManager.getBaseCurrency();
        tvSubtitle.setText(getString(R.string.rates_dialog_subtitle, baseCurrency));

        setupCurrencySpinner(baseCurrency);
        setupInputListeners();
        loadRatesList();

        btnSync.setOnClickListener(v -> {
            ExchangeRateSyncWorker.triggerImmediateSync(requireContext());
            Toast.makeText(requireContext(), R.string.main_toast_syncing_rates, Toast.LENGTH_SHORT).show();
            new Handler(Looper.getMainLooper()).postDelayed(this::loadRatesList, 1500);
        });

        btnClose.setOnClickListener(v -> dismiss());
    }

    private void setupCurrencySpinner(String baseCurrency) {
        CurrencySpinnerAdapter spinnerAdapter = new CurrencySpinnerAdapter(requireContext(), CurrencyUtils.SUPPORTED_CURRENCIES);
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
        if (!isAdded()) {
            return;
        }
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

    @Override
    public void onStart() {
        super.onStart();
        if (getDialog() != null && getDialog().getWindow() != null) {
            getDialog().getWindow().setLayout(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT
            );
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
                convertView = LayoutInflater.from(requireContext())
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

            Glide.with(requireContext())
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

            // Convertir de fromCurrency a baseCurrency
            double amountInBase;
            if (fromCurrency.equalsIgnoreCase(baseCurrency)) {
                amountInBase = amount;
            } else {
                ExchangeRate fromRate = repository.getExchangeRate(fromCurrency);
                if (fromRate != null && fromRate.getRateToBase() > 0) {
                    amountInBase = amount * fromRate.getRateToBase();
                } else {
                    return -1; // Sin tasa registrada para la moneda origen
                }
            }

            // Convertir de baseCurrency a targetCurrency
            if (targetCurrency.equalsIgnoreCase(baseCurrency)) {
                return amountInBase;
            } else {
                ExchangeRate targetRate = repository.getExchangeRate(targetCurrency);
                if (targetRate != null && targetRate.getRateToBase() > 0) {
                    return amountInBase / targetRate.getRateToBase();
                } else {
                    return -1; // Sin tasa registrada para la moneda destino
                }
            }
        }
    }
}
