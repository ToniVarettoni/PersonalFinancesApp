package com.example.personalfinanceapp.util;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ArrayAdapter;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.bumptech.glide.Glide;
import com.example.personalfinanceapp.R;

import java.util.List;

/**
 * Adaptador personalizado para desplegables de divisa con la bandera correspondiente de flagcdn.com
 */
public class CurrencySpinnerAdapter extends ArrayAdapter<String> {

    private final LayoutInflater inflater;

    public CurrencySpinnerAdapter(@NonNull Context context, @NonNull List<String> currencies) {
        super(context, 0, currencies);
        this.inflater = LayoutInflater.from(context);
    }

    @NonNull
    @Override
    public View getView(int position, @Nullable View convertView, @NonNull ViewGroup parent) {
        return createCurrencyView(position, convertView, parent);
    }

    @Override
    public View getDropDownView(int position, @Nullable View convertView, @NonNull ViewGroup parent) {
        return createCurrencyView(position, convertView, parent);
    }

    private View createCurrencyView(int position, View convertView, ViewGroup parent) {
        if (convertView == null) {
            convertView = inflater.inflate(R.layout.item_currency_spinner, parent, false);
        }

        ImageView ivFlag = convertView.findViewById(R.id.ivSpinnerFlag);
        TextView tvCurrency = convertView.findViewById(R.id.tvSpinnerCurrency);

        String currencyCode = getItem(position);
        if (currencyCode != null) {
            tvCurrency.setText(currencyCode);
            Glide.with(getContext())
                    .load(CurrencyUtils.getFlagUrl(currencyCode))
                    .placeholder(android.R.drawable.ic_menu_mapmode)
                    .error(android.R.drawable.ic_menu_mapmode)
                    .into(ivFlag);
        }

        return convertView;
    }
}
