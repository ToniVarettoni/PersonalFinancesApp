package com.example.personalfinanceapp.ui.budget;

import android.os.Bundle;
import android.text.TextUtils;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.DialogFragment;

import com.example.personalfinanceapp.R;
import com.example.personalfinanceapp.data.local.FinanceRepository;
import com.example.personalfinanceapp.data.local.SessionManager;
import com.example.personalfinanceapp.data.model.MonthlyBudget;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.textfield.TextInputEditText;

/**
 * DialogFragment para definir o editar el presupuesto mensual del usuario.
 */
public class SetBudgetDialogFragment extends DialogFragment {

    public interface OnBudgetSavedListener {
        void onBudgetSaved();
    }

    private OnBudgetSavedListener listener;
    private FinanceRepository repository;
    private SessionManager sessionManager;

    public static SetBudgetDialogFragment newInstance() {
        return new SetBudgetDialogFragment();
    }

    public void setOnBudgetSavedListener(OnBudgetSavedListener listener) {
        this.listener = listener;
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.dialog_set_budget, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        repository = new FinanceRepository(requireContext());
        sessionManager = new SessionManager(requireContext());

        TextView tvSubtitle = view.findViewById(R.id.tvBudgetDialogSubtitle);
        TextInputEditText etAmount = view.findViewById(R.id.etBudgetAmount);
        MaterialButton btnCancel = view.findViewById(R.id.btnCancelBudget);
        MaterialButton btnSave = view.findViewById(R.id.btnSaveBudget);

        String monthYear = FinanceRepository.getCurrentMonthYearKey();
        String baseCurrency = sessionManager.getBaseCurrency();
        tvSubtitle.setText(getString(R.string.budget_dialog_subtitle_format, baseCurrency, monthYear));

        MonthlyBudget current = repository.getMonthlyBudget(sessionManager.getUserId(), monthYear);
        if (current != null && current.getTotalAmount() > 0) {
            etAmount.setText(String.valueOf(current.getTotalAmount()));
        }

        btnCancel.setOnClickListener(v -> dismiss());

        btnSave.setOnClickListener(v -> {
            String raw = etAmount.getText() != null ? etAmount.getText().toString().trim() : "";
            if (TextUtils.isEmpty(raw)) {
                Toast.makeText(requireContext(), R.string.budget_dialog_toast_invalid, Toast.LENGTH_SHORT).show();
                return;
            }
            try {
                double amount = Double.parseDouble(raw);
                if (amount <= 0) {
                    Toast.makeText(requireContext(), R.string.budget_dialog_toast_must_be_positive, Toast.LENGTH_SHORT).show();
                    return;
                }
                repository.saveMonthlyBudget(sessionManager.getUserId(), monthYear, amount);
                Toast.makeText(requireContext(), R.string.budget_dialog_toast_saved, Toast.LENGTH_SHORT).show();
                if (listener != null) {
                    listener.onBudgetSaved();
                }
                dismiss();
            } catch (NumberFormatException e) {
                Toast.makeText(requireContext(), R.string.budget_dialog_toast_invalid, Toast.LENGTH_SHORT).show();
            }
        });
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
}
