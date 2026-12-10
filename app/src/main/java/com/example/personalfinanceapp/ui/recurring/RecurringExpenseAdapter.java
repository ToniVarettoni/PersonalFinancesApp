package com.example.personalfinanceapp.ui.recurring;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.BaseAdapter;
import android.widget.TextView;

import com.example.personalfinanceapp.R;
import com.example.personalfinanceapp.data.model.RecurringExpense;
import com.example.personalfinanceapp.util.CurrencyUtils;
import com.google.android.material.button.MaterialButton;

import java.util.List;

/**
 * Adaptador para la lista de suscripciones y gastos fijos mensuales.
 */
public class RecurringExpenseAdapter extends BaseAdapter {

    public interface OnDeleteListener {
        void onDelete(RecurringExpense item);
    }

    private final List<RecurringExpense> items;
    private final LayoutInflater inflater;
    private final OnDeleteListener deleteListener;

    public RecurringExpenseAdapter(Context context, List<RecurringExpense> items, OnDeleteListener deleteListener) {
        this.items = items;
        this.inflater = LayoutInflater.from(context);
        this.deleteListener = deleteListener;
    }

    @Override
    public int getCount() {
        return items.size();
    }

    @Override
    public RecurringExpense getItem(int position) {
        return items.get(position);
    }

    @Override
    public long getItemId(int position) {
        return items.get(position).getId();
    }

    @Override
    public View getView(int position, View convertView, ViewGroup parent) {
        ViewHolder holder;
        if (convertView == null) {
            convertView = inflater.inflate(R.layout.item_recurring_expense, parent, false);
            holder = new ViewHolder();
            holder.tvTitle = convertView.findViewById(R.id.tvRecurringTitle);
            holder.tvMeta = convertView.findViewById(R.id.tvRecurringMeta);
            holder.tvAmount = convertView.findViewById(R.id.tvRecurringAmount);
            holder.btnDelete = convertView.findViewById(R.id.btnDeleteRecurring);
            convertView.setTag(holder);
        } else {
            holder = (ViewHolder) convertView.getTag();
        }

        RecurringExpense item = getItem(position);
        holder.tvTitle.setText(item.getTitle());
        holder.tvMeta.setText(item.getCategory() + " • Día " + item.getBillingDay() + " de cada mes");
        holder.tvAmount.setText(CurrencyUtils.formatAmount(item.getAmountOriginal(), item.getCurrencyCode()));
        holder.btnDelete.setOnClickListener(v -> deleteListener.onDelete(item));

        return convertView;
    }

    private static class ViewHolder {
        TextView tvTitle;
        TextView tvMeta;
        TextView tvAmount;
        MaterialButton btnDelete;
    }
}
