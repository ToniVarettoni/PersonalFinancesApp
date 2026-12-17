package com.example.personalfinanceapp.ui.expense;

import android.Manifest;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.os.Bundle;
import android.os.Environment;
import android.text.Editable;
import android.text.TextUtils;
import android.text.TextWatcher;
import android.view.View;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.ImageView;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import androidx.core.content.FileProvider;

import com.bumptech.glide.Glide;
import com.example.personalfinanceapp.R;
import com.example.personalfinanceapp.data.local.FinanceRepository;
import com.example.personalfinanceapp.data.local.SessionManager;
import com.example.personalfinanceapp.data.model.Expense;
import com.example.personalfinanceapp.data.model.MonthlyBudget;
import com.example.personalfinanceapp.data.remote.FrankfurterResponse;
import com.example.personalfinanceapp.data.remote.RetrofitClient;
import com.example.personalfinanceapp.util.CurrencySpinnerAdapter;
import com.example.personalfinanceapp.util.CurrencyUtils;
import com.google.android.material.appbar.MaterialToolbar;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.textfield.TextInputEditText;

import java.io.File;
import java.io.IOException;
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
 * Pantalla para registrar un gasto con conversión multidivisa y adjunto de imagen (galería o cámara).
 */
public class AddExpenseActivity extends AppCompatActivity {

    public static final String EXTRA_EXPENSE_ID = "expense_id";

    private TextInputEditText etTitle;
    private TextInputEditText etAmount;
    private TextInputEditText etDescription;
    private Spinner spCurrency;
    private Spinner spCategory;
    private TextView tvConversionPreview;
    private ImageView ivReceiptPreview;
    private MaterialButton btnSaveExpense;

    private FinanceRepository repository;
    private SessionManager sessionManager;

    private Expense editingExpense;
    private List<String> userCategories;
    private Uri selectedImageUri;
    private Uri pendingCameraUri;

    private final ActivityResultLauncher<String[]> galleryLauncher =
            registerForActivityResult(new ActivityResultContracts.OpenDocument(), uri -> {
                if (uri != null) {
                    try {
                        getContentResolver().takePersistableUriPermission(
                                uri, Intent.FLAG_GRANT_READ_URI_PERMISSION);
                    } catch (SecurityException ignored) {
                        // Algunos proveedores no soportan permisos persistentes.
                    }
                    selectedImageUri = uri;
                    showReceiptPreview(uri);
                }
            });

    private final ActivityResultLauncher<Uri> cameraLauncher =
            registerForActivityResult(new ActivityResultContracts.TakePicture(), success -> {
                if (success && pendingCameraUri != null) {
                    selectedImageUri = pendingCameraUri;
                    showReceiptPreview(pendingCameraUri);
                }
            });

    private final ActivityResultLauncher<String> cameraPermissionLauncher =
            registerForActivityResult(new ActivityResultContracts.RequestPermission(), granted -> {
                if (granted) {
                    launchCamera();
                } else {
                    Toast.makeText(this, R.string.expense_add_toast_camera_denied, Toast.LENGTH_SHORT).show();
                }
            });

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_add_expense);

        repository = new FinanceRepository(this);
        sessionManager = new SessionManager(this);

        MaterialToolbar toolbar = findViewById(R.id.toolbarAddExpense);
        toolbar.setNavigationOnClickListener(v -> finish());

        bindViews();
        setupSpinners();
        setupListeners();
        loadExpenseForEditIfPresent(toolbar);
    }

    private void loadExpenseForEditIfPresent(MaterialToolbar toolbar) {
        long expenseId = getIntent().getLongExtra(EXTRA_EXPENSE_ID, -1L);
        if (expenseId <= 0) {
            return;
        }
        editingExpense = repository.getExpenseById(expenseId);
        if (editingExpense == null) {
            return;
        }

        toolbar.setTitle(R.string.expense_edit_toolbar_title);
        btnSaveExpense.setText(R.string.expense_edit_btn_save);

        etTitle.setText(editingExpense.getTitle());
        etAmount.setText(String.valueOf(editingExpense.getAmountOriginal()));
        if (editingExpense.getDescription() != null) {
            etDescription.setText(editingExpense.getDescription());
        }

        int currencyIndex = CurrencyUtils.SUPPORTED_CURRENCIES.indexOf(editingExpense.getCurrencyCode());
        if (currencyIndex >= 0) {
            spCurrency.setSelection(currencyIndex);
        }
        int categoryIndex = userCategories != null
                ? userCategories.indexOf(editingExpense.getCategory())
                : -1;
        if (categoryIndex >= 0) {
            spCategory.setSelection(categoryIndex);
        }
        if (editingExpense.getImageUri() != null && !editingExpense.getImageUri().isEmpty()) {
            selectedImageUri = Uri.parse(editingExpense.getImageUri());
            showReceiptPreview(selectedImageUri);
        }
        updateConversionPreview();
    }

    private void bindViews() {
        etTitle = findViewById(R.id.etExpenseTitle);
        etAmount = findViewById(R.id.etExpenseAmount);
        etDescription = findViewById(R.id.etExpenseDescription);
        spCurrency = findViewById(R.id.spExpenseCurrency);
        spCategory = findViewById(R.id.spExpenseCategory);
        tvConversionPreview = findViewById(R.id.tvConversionPreview);
        ivReceiptPreview = findViewById(R.id.ivReceiptPreview);
        btnSaveExpense = findViewById(R.id.btnSaveExpense);
    }

    private void setupSpinners() {
        CurrencySpinnerAdapter currencyAdapter = new CurrencySpinnerAdapter(this, CurrencyUtils.SUPPORTED_CURRENCIES);
        spCurrency.setAdapter(currencyAdapter);

        int baseIndex = CurrencyUtils.SUPPORTED_CURRENCIES.indexOf(sessionManager.getBaseCurrency());
        if (baseIndex >= 0) {
            spCurrency.setSelection(baseIndex);
        }

        userCategories = repository.getCategoryNames(sessionManager.getUserId());
        ArrayAdapter<String> categoryAdapter = new ArrayAdapter<>(
                this, android.R.layout.simple_spinner_item, userCategories);
        categoryAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spCategory.setAdapter(categoryAdapter);
    }

    private void setupListeners() {
        MaterialButton btnPickGallery = findViewById(R.id.btnPickGallery);
        MaterialButton btnTakePhoto = findViewById(R.id.btnTakePhoto);

        btnPickGallery.setOnClickListener(v -> galleryLauncher.launch(new String[]{"image/*"}));
        btnTakePhoto.setOnClickListener(v -> checkCameraPermissionAndLaunch());
        btnSaveExpense.setOnClickListener(v -> saveExpense());

        etAmount.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {
            }

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                updateConversionPreview();
            }

            @Override
            public void afterTextChanged(Editable s) {
            }
        });

        spCurrency.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                updateConversionPreview();
            }

            @Override
            public void onNothingSelected(AdapterView<?> parent) {
            }
        });
    }

    private void updateConversionPreview() {
        String raw = etAmount.getText() != null ? etAmount.getText().toString().trim() : "";
        if (raw.isEmpty()) {
            tvConversionPreview.setText("");
            return;
        }
        try {
            double amount = Double.parseDouble(raw);
            String selectedCurrency = (String) spCurrency.getSelectedItem();
            String baseCurrency = sessionManager.getBaseCurrency();
            double converted = repository.convertToBaseCurrency(amount, selectedCurrency, baseCurrency);
            if (converted >= 0) {
                tvConversionPreview.setText(getString(R.string.expense_add_conversion_preview, CurrencyUtils.formatAmount(converted, baseCurrency)));
            } else {
                tvConversionPreview.setText(R.string.expense_add_conversion_pending);
            }
        } catch (NumberFormatException e) {
            tvConversionPreview.setText("");
        }
    }

    private void checkCameraPermissionAndLaunch() {
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.CAMERA)
                == PackageManager.PERMISSION_GRANTED) {
            launchCamera();
        } else {
            cameraPermissionLauncher.launch(Manifest.permission.CAMERA);
        }
    }

    private void launchCamera() {
        try {
            File storageDir = getExternalFilesDir(Environment.DIRECTORY_PICTURES);
            String timeStamp = new SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(new Date());
            File imageFile = File.createTempFile("RECEIPT_" + timeStamp + "_", ".jpg", storageDir);
            pendingCameraUri = FileProvider.getUriForFile(
                    this, getPackageName() + ".fileprovider", imageFile);
            cameraLauncher.launch(pendingCameraUri);
        } catch (IOException e) {
            Toast.makeText(this, R.string.expense_add_toast_file_error, Toast.LENGTH_SHORT).show();
        }
    }

    private void showReceiptPreview(Uri uri) {
        ivReceiptPreview.setVisibility(View.VISIBLE);
        Glide.with(this)
                .load(uri)
                .centerCrop()
                .into(ivReceiptPreview);
    }

    private void saveExpense() {
        String title = etTitle.getText() != null ? etTitle.getText().toString().trim() : "";
        String rawAmount = etAmount.getText() != null ? etAmount.getText().toString().trim() : "";
        String description = etDescription.getText() != null ? etDescription.getText().toString().trim() : "";
        String currency = (String) spCurrency.getSelectedItem();
        String category = (String) spCategory.getSelectedItem();
        String baseCurrency = sessionManager.getBaseCurrency();

        if (TextUtils.isEmpty(title) || TextUtils.isEmpty(rawAmount)) {
            Toast.makeText(this, R.string.expense_add_toast_empty_fields, Toast.LENGTH_SHORT).show();
            return;
        }

        double amountOriginal;
        try {
            amountOriginal = Double.parseDouble(rawAmount);
            if (amountOriginal <= 0) {
                Toast.makeText(this, R.string.expense_add_toast_amount_must_be_positive, Toast.LENGTH_SHORT).show();
                return;
            }
        } catch (NumberFormatException e) {
            Toast.makeText(this, R.string.expense_add_toast_amount_invalid, Toast.LENGTH_SHORT).show();
            return;
        }

        double converted = repository.convertToBaseCurrency(amountOriginal, currency, baseCurrency);
        if (converted >= 0) {
            persistExpense(title, amountOriginal, currency, converted, category, description);
        } else {
            fetchRateFromApiAndPersist(title, amountOriginal, currency, category, description, baseCurrency);
        }
    }

    private void fetchRateFromApiAndPersist(
            String title, double amountOriginal, String currency,
            String category, String description, String baseCurrency) {

        Toast.makeText(this, R.string.expense_add_toast_fetching_rate, Toast.LENGTH_SHORT).show();
        RetrofitClient.getFrankfurterService()
                .getLatestRates(baseCurrency)
                .enqueue(new Callback<FrankfurterResponse>() {
                    @Override
                    public void onResponse(@NonNull Call<FrankfurterResponse> call,
                                           @NonNull Response<FrankfurterResponse> response) {
                        if (response.isSuccessful() && response.body() != null
                                && response.body().getRates() != null) {
                            Map<String, Double> ratesToBase = new HashMap<>();
                            ratesToBase.put(baseCurrency, 1.0);
                            for (Map.Entry<String, Double> entry : response.body().getRates().entrySet()) {
                                if (entry.getValue() != null && entry.getValue() > 0) {
                                    ratesToBase.put(entry.getKey().toUpperCase(Locale.ROOT), 1.0 / entry.getValue());
                                }
                            }
                            repository.saveExchangeRates(ratesToBase, System.currentTimeMillis());

                            double converted = repository.convertToBaseCurrency(
                                    amountOriginal, currency, baseCurrency);
                            if (converted < 0) {
                                converted = amountOriginal;
                            }
                            persistExpense(title, amountOriginal, currency, converted, category, description);
                        } else {
                            Toast.makeText(AddExpenseActivity.this,
                                    R.string.expense_add_toast_rate_error,
                                    Toast.LENGTH_SHORT).show();
                            persistExpense(title, amountOriginal, currency, amountOriginal, category, description);
                        }
                    }

                    @Override
                    public void onFailure(@NonNull Call<FrankfurterResponse> call, @NonNull Throwable t) {
                        Toast.makeText(AddExpenseActivity.this,
                                R.string.expense_add_toast_offline_rate, Toast.LENGTH_SHORT).show();
                        persistExpense(title, amountOriginal, currency, amountOriginal, category, description);
                    }
                });
    }

    private void persistExpense(
            String title, double amountOriginal, String currency,
            double amountConverted, String category, String description) {

        long userId = sessionManager.getUserId();
        String baseCurrency = sessionManager.getBaseCurrency();
        String monthYear = FinanceRepository.getCurrentMonthYearKey();
        MonthlyBudget budget = repository.getMonthlyBudget(userId, monthYear);
        double totalBudget = budget != null ? budget.getTotalAmount() : 0.0;
        double currentSpent = repository.getCurrentMonthSpent(userId);
        double available = totalBudget - currentSpent;

        if (editingExpense != null) {
            long[] bounds = FinanceRepository.getCurrentMonthBounds();
            if (editingExpense.getDateTimestamp() >= bounds[0]
                    && editingExpense.getDateTimestamp() < bounds[1]) {
                available += editingExpense.getAmountConverted();
            }
        }

        if (totalBudget <= 0) {
            Toast.makeText(this,
                    R.string.expense_add_toast_no_budget,
                    Toast.LENGTH_LONG).show();
            return;
        }

        if (amountConverted > available + 0.001) {
            Toast.makeText(this,
                    getString(R.string.expense_add_toast_insufficient_balance,
                            CurrencyUtils.formatAmount(amountConverted, baseCurrency),
                            CurrencyUtils.formatAmount(Math.max(0.0, available), baseCurrency)),
                    Toast.LENGTH_LONG).show();
            return;
        }

        if (editingExpense != null) {
            editingExpense.setTitle(title);
            editingExpense.setAmountOriginal(amountOriginal);
            editingExpense.setCurrencyCode(currency);
            editingExpense.setAmountConverted(amountConverted);
            editingExpense.setCategory(category);
            editingExpense.setDescription(description.isEmpty() ? null : description);
            editingExpense.setImageUri(selectedImageUri != null ? selectedImageUri.toString() : null);

            int updated = repository.updateExpense(editingExpense);
            if (updated > 0) {
                Toast.makeText(this, R.string.expense_add_toast_updated, Toast.LENGTH_SHORT).show();
                finish();
            } else {
                Toast.makeText(this, R.string.expense_add_toast_update_error, Toast.LENGTH_SHORT).show();
            }
            return;
        }

        Expense expense = new Expense();
        expense.setUserId(sessionManager.getUserId());
        expense.setTitle(title);
        expense.setAmountOriginal(amountOriginal);
        expense.setCurrencyCode(currency);
        expense.setAmountConverted(amountConverted);
        expense.setCategory(category);
        expense.setDescription(description.isEmpty() ? null : description);
        expense.setImageUri(selectedImageUri != null ? selectedImageUri.toString() : null);
        expense.setDateTimestamp(System.currentTimeMillis());
        expense.setRecurring(false);

        long id = repository.addExpense(expense);
        if (id > 0) {
            Toast.makeText(this, R.string.expense_add_toast_saved, Toast.LENGTH_SHORT).show();
            finish();
        } else {
            Toast.makeText(this, R.string.expense_add_toast_save_error, Toast.LENGTH_SHORT).show();
        }
    }
}
