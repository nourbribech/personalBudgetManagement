package com.example.gestion.controllers;

import com.example.gestion.User.User;
import com.example.gestion.account.Account;
import com.example.gestion.account.AccountType;
import com.example.gestion.account.CurrentAccount;
import com.example.gestion.account.SavingsAccount;
import com.example.gestion.service.AccountService;
import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.TextField;
import javafx.scene.layout.VBox;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Currency;
import java.util.UUID;

/** Form used both to create an account and to edit an existing one ({@link #setAccount}). */
public class AddAccountController {

    @FXML private Label titleLabel;
    @FXML private Label subtitleLabel;
    @FXML private ComboBox<AccountType> accountTypeCombo;
    @FXML private TextField accountNameField;
    @FXML private TextField initialBalanceField;
    @FXML private ComboBox<String> currencyCombo;

    @FXML private VBox currentAccountSection;
    @FXML private TextField overdraftField;
    @FXML private TextField monthlyFeeField;

    @FXML private VBox savingsAccountSection;
    @FXML private TextField interestRateField;
    @FXML private TextField minimumBalanceField;
    @FXML private TextField withdrawalLimitField;

    @FXML private Button saveButton;

    private final AccountService accountService = AccountService.getInstance();
    private User currentUser;
    private Account editedAccount;

    public interface OnAccountAddedListener {
        void onAccountAdded();
    }

    private OnAccountAddedListener onAccountAddedListener;

    @FXML
    public void initialize() {
        accountTypeCombo.getItems().addAll(AccountType.values());
        accountTypeCombo.getSelectionModel().selectFirst();
        accountTypeCombo.valueProperty().addListener((obs, oldVal, newVal) -> updateSections());

        currencyCombo.getItems().addAll("TND", "EUR", "USD", "GBP", "CAD", "CHF", "JPY");
        currencyCombo.getSelectionModel().selectFirst();

        initialBalanceField.setTextFormatter(UiUtils.decimalFormatter());
        overdraftField.setTextFormatter(UiUtils.decimalFormatter());
        monthlyFeeField.setTextFormatter(UiUtils.decimalFormatter());
        interestRateField.setTextFormatter(UiUtils.percentFormatter());
        minimumBalanceField.setTextFormatter(UiUtils.decimalFormatter());
        withdrawalLimitField.setTextFormatter(UiUtils.integerFormatter());

        // Hidden sections must not take any space
        currentAccountSection.managedProperty().bind(currentAccountSection.visibleProperty());
        savingsAccountSection.managedProperty().bind(savingsAccountSection.visibleProperty());
        updateSections();
    }

    private void updateSections() {
        AccountType type = accountTypeCombo.getValue();
        currentAccountSection.setVisible(type == AccountType.CURRENT);
        savingsAccountSection.setVisible(type == AccountType.SAVINGS);
    }

    public void setUser(User user) {
        this.currentUser = user;
    }

    public void setOnAccountAdded(OnAccountAddedListener listener) {
        this.onAccountAddedListener = listener;
    }

    /** Switches the form to edit mode. Type, currency and balance cannot be changed. */
    public void setAccount(Account account) {
        this.editedAccount = account;
        titleLabel.setText("Modifier le compte");
        subtitleLabel.setText("Le type, la devise et le solde ne sont pas modifiables");
        saveButton.setText("Enregistrer");

        accountTypeCombo.setValue(account.getType());
        accountTypeCombo.setDisable(true);
        currencyCombo.setValue(account.getCurrency().getCurrencyCode());
        currencyCombo.setDisable(true);
        initialBalanceField.setText(account.getBalance().setScale(2, RoundingMode.HALF_UP).toPlainString());
        initialBalanceField.setDisable(true);
        accountNameField.setText(account.getAccountName());

        if (account instanceof CurrentAccount c) {
            overdraftField.setText(c.getOverdraftLimit().toPlainString());
            monthlyFeeField.setText(c.getMonthlyFee().toPlainString());
        } else if (account instanceof SavingsAccount s) {
            interestRateField.setText(s.getInterestRate().multiply(BigDecimal.valueOf(100))
                    .stripTrailingZeros().toPlainString());
            minimumBalanceField.setText(s.getMinimumBalance().toPlainString());
            withdrawalLimitField.setText(String.valueOf(s.getWithdrawalLimit()));
        }
    }

    @FXML
    private void handleAddAccount() {
        String name = accountNameField.getText().trim();
        if (name.isEmpty()) {
            UiUtils.error("Le nom du compte est obligatoire.");
            return;
        }
        if (currencyCombo.getValue() == null || accountTypeCombo.getValue() == null) {
            UiUtils.error("Veuillez choisir le type et la devise du compte.");
            return;
        }

        try {
            BigDecimal overdraft = UiUtils.parseAmount(overdraftField.getText(), BigDecimal.ZERO);
            BigDecimal fee = UiUtils.parseAmount(monthlyFeeField.getText(), BigDecimal.ZERO);
            BigDecimal ratePercent = UiUtils.parseAmount(interestRateField.getText(), BigDecimal.ZERO);
            BigDecimal minBalance = UiUtils.parseAmount(minimumBalanceField.getText(), BigDecimal.ZERO);
            int withdrawalLimit = withdrawalLimitField.getText().isBlank() ? 0
                    : Integer.parseInt(withdrawalLimitField.getText().trim());

            if (ratePercent.compareTo(BigDecimal.valueOf(100)) > 0) {
                UiUtils.error("Le taux d'intérêt doit être compris entre 0 et 100 %.");
                return;
            }
            // Stored as a fraction: 2.5 % -> 0.025
            BigDecimal rate = ratePercent.divide(BigDecimal.valueOf(100), 6, RoundingMode.HALF_UP);

            if (editedAccount != null) {
                saveChanges(name, overdraft, fee, rate, minBalance, withdrawalLimit);
                return;
            }

            if (initialBalanceField.getText().isBlank()) {
                UiUtils.error("Le solde initial est obligatoire (0 si le compte est vide).");
                return;
            }
            BigDecimal initialBalance = UiUtils.parseAmount(initialBalanceField.getText(), BigDecimal.ZERO);
            Currency currency = Currency.getInstance(currencyCombo.getValue());
            String id = "ACC-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase();

            Account account;
            if (accountTypeCombo.getValue() == AccountType.CURRENT) {
                account = new CurrentAccount(id, name, currency, initialBalance, overdraft, fee, BigDecimal.valueOf(100));
            } else {
                if (initialBalance.compareTo(minBalance) < 0) {
                    UiUtils.error("Le solde initial doit être au moins égal au solde minimum.");
                    return;
                }
                account = new SavingsAccount(id, name, currency, initialBalance, rate, minBalance,
                        withdrawalLimit, BigDecimal.ZERO);
            }

            if (currentUser == null) {
                UiUtils.error("Aucun utilisateur connecté.");
                return;
            }
            accountService.addAccount(account, currentUser);
            currentUser.addAccount(account);
            notifyListener();
            UiUtils.info("Compte « " + name + " » ajouté avec succès.");
            UiUtils.close(accountNameField);

        } catch (NumberFormatException e) {
            UiUtils.error("Veuillez saisir des valeurs numériques valides.");
        } catch (RuntimeException e) {
            UiUtils.error(e.getMessage());
        }
    }

    private void saveChanges(String name, BigDecimal overdraft, BigDecimal fee, BigDecimal rate,
                             BigDecimal minBalance, int withdrawalLimit) {
        editedAccount.setAccountName(name);
        if (editedAccount instanceof CurrentAccount c) {
            if (c.getBalance().add(overdraft).signum() < 0) {
                UiUtils.error("Le découvert ne peut pas être inférieur au solde négatif actuel.");
                return;
            }
            c.setOverdraftLimit(overdraft);
            c.setMonthlyFee(fee);
        } else if (editedAccount instanceof SavingsAccount s) {
            s.setInterestRate(rate);
            s.setMinimumBalance(minBalance);
            s.setWithdrawalLimit(withdrawalLimit);
        }
        accountService.updateAccount(editedAccount);
        notifyListener();
        UiUtils.close(accountNameField);
    }

    private void notifyListener() {
        if (onAccountAddedListener != null) {
            onAccountAddedListener.onAccountAdded();
        }
    }

    @FXML
    private void handleCancel() {
        UiUtils.close(accountNameField);
    }
}
