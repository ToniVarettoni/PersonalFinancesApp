package com.example.personalfinanceapp.ui.expense;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.BaseAdapter;
import android.widget.ImageView;
import android.widget.TextView;

import com.bumptech.glide.Glide;
import com.example.personalfinanceapp.R;
import com.example.personalfinanceapp.data.model.Expense;
import com.example.personalfinanceapp.util.CurrencyUtils;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Custom BaseAdapter para el ListView del historial de gastos con emoji de categoría y bandera vía Glide.
 */
public class ExpenseCustomAdapter extends BaseAdapter {

    private final Context context;
    private final List<Expense> expenses;
    private final String baseCurrency;
    private final Map<String, String> categoryEmojis;
    private final LayoutInflater inflater;
    private final SimpleDateFormat dateFormat = new SimpleDateFormat("dd/MM/yyyy", Locale.getDefault());

    public ExpenseCustomAdapter(Context context, List<Expense> expenses, String baseCurrency) {
        this(context, expenses, baseCurrency, null);
    }

    public ExpenseCustomAdapter(Context context, List<Expense> expenses, String baseCurrency,
                                Map<String, String> categoryEmojis) {
        this.context = context;
        this.expenses = expenses;
        this.baseCurrency = baseCurrency;
        this.categoryEmojis = categoryEmojis;
        this.inflater = LayoutInflater.from(context);
    }

    @Override
    public int getCount() {
        return expenses.size();
    }

    @Override
    public Expense getItem(int position) {
        return expenses.get(position);
    }

    @Override
    public long getItemId(int position) {
        return expenses.get(position).getId();
    }

    @Override
    public View getView(int position, View convertView, ViewGroup parent) {
        ViewHolder holder;
        if (convertView == null) {
            convertView = inflater.inflate(R.layout.item_expense, parent, false);
            holder = new ViewHolder();
            holder.tvEmoji = convertView.findViewById(R.id.tvItemCategoryEmoji);
            holder.ivFlag = convertView.findViewById(R.id.ivItemFlag);
            holder.tvTitle = convertView.findViewById(R.id.tvItemTitle);
            holder.tvCategoryDate = convertView.findViewById(R.id.tvItemCategoryDate);
            holder.tvOriginalAmount = convertView.findViewById(R.id.tvItemOriginalAmount);
            holder.tvConvertedAmount = convertView.findViewById(R.id.tvItemConvertedAmount);
            convertView.setTag(holder);
        } else {
            holder = (ViewHolder) convertView.getTag();
        }

        Expense expense = getItem(position);

        holder.tvTitle.setText(expense.getTitle());
        String formattedDate = dateFormat.format(new Date(expense.getDateTimestamp()));
        holder.tvCategoryDate.setText(expense.getCategory() + " • " + formattedDate);

        holder.tvOriginalAmount.setText(CurrencyUtils.formatAmount(
                expense.getAmountOriginal(), expense.getCurrencyCode()));
        holder.tvConvertedAmount.setText("= " + CurrencyUtils.formatAmount(
                expense.getAmountConverted(), baseCurrency));

        // Emoji de la categoría
        String emoji = resolveEmoji(expense.getCategory());
        holder.tvEmoji.setText(emoji);

        // Bandera de la divisa cargada con Glide desde flagcdn.com
        Glide.with(context)
                .load(CurrencyUtils.getFlagUrl(expense.getCurrencyCode()))
                .placeholder(android.R.drawable.ic_menu_mapmode)
                .error(android.R.drawable.ic_menu_mapmode)
                .into(holder.ivFlag);

        return convertView;
    }

    private String resolveEmoji(String category) {
        if (categoryEmojis != null && categoryEmojis.containsKey(category)) {
            String emoji = categoryEmojis.get(category);
            if (emoji != null && !emoji.isEmpty()) {
                return emoji;
            }
        }
        return CurrencyUtils.getCategoryEmoji(category);
    }

    private static class ViewHolder {
        TextView tvEmoji;
        ImageView ivFlag;
        TextView tvTitle;
        TextView tvCategoryDate;
        TextView tvOriginalAmount;
        TextView tvConvertedAmount;
    }
}
