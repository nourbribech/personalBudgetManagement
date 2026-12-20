package com.example.gestion.controllers;

import com.example.gestion.account.Account;
import com.example.gestion.transaction.Transaction;
import javafx.fxml.FXMLLoader;
import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.Alert;
import javafx.scene.control.ButtonType;
import javafx.scene.control.ListCell;
import javafx.scene.control.TextFormatter;
import javafx.stage.Modality;
import javafx.stage.Stage;
import javafx.stage.Window;
import javafx.util.StringConverter;

import java.io.IOException;
import java.math.BigDecimal;
import java.util.Currency;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.TreeMap;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

/** Small helpers shared by the controllers: windows, alerts, number parsing and formatting. */
public final class UiUtils {

    private static final String FXML_BASE = "/com/example/gestion/";
    private static final String STYLESHEET = FXML_BASE + "styles.css";
    private static final Pattern DECIMAL_INPUT = Pattern.compile("\\d*([.,]\\d{0,2})?");
    private static final Pattern PERCENT_INPUT = Pattern.compile("\\d*([.,]\\d{0,4})?");

    private UiUtils() {}

    // ------------------------------------------------------------------ windows

    /**
     * Loads an FXML file in a new window. {@code init} receives the controller before the window is
     * shown. When {@code owner} is given the window is modal and this call blocks until it is closed.
     */
    public static <C> C openWindow(String fxml, String title, Window owner, Consumer<C> init) {
        try {
            FXMLLoader loader = new FXMLLoader(UiUtils.class.getResource(FXML_BASE + fxml));
            Parent root = loader.load();
            Scene scene = new Scene(root);
            applyStyles(scene);
            Stage stage = new Stage();
            stage.setTitle(title);
            stage.setScene(scene);
            C controller = loader.getController();
            if (init != null) {
                init.accept(controller);
            }
            if (owner != null) {
                stage.initOwner(owner);
                stage.initModality(Modality.WINDOW_MODAL);
                stage.showAndWait();
            } else {
                stage.show();
            }
            return controller;
        } catch (IOException e) {
            e.printStackTrace();
            error("Impossible d'ouvrir la fenêtre « " + title + " » : " + e.getMessage());
            return null;
        }
    }

    public static void applyStyles(Scene scene) {
        String css = Objects.requireNonNull(UiUtils.class.getResource(STYLESHEET)).toExternalForm();
        if (!scene.getStylesheets().contains(css)) {
            scene.getStylesheets().add(css);
        }
    }

    public static Window windowOf(Node node) {
        return node != null && node.getScene() != null ? node.getScene().getWindow() : null;
    }

    public static void close(Node node) {
        Window w = windowOf(node);
        if (w instanceof Stage s) s.close();
    }

    // ------------------------------------------------------------------ alerts

    public static void info(String message) {
        show(Alert.AlertType.INFORMATION, "Information", message);
    }

    public static void warning(String message) {
        show(Alert.AlertType.WARNING, "Attention", message);
    }

    public static void error(String message) {
        show(Alert.AlertType.ERROR, "Erreur", message);
    }

    public static boolean confirm(String header, String message) {
        Alert alert = new Alert(Alert.AlertType.CONFIRMATION, message, ButtonType.OK, ButtonType.CANCEL);
        alert.setTitle("Confirmation");
        alert.setHeaderText(header);
        styleDialog(alert);
        return alert.showAndWait().filter(b -> b == ButtonType.OK).isPresent();
    }

    private static void show(Alert.AlertType type, String title, String message) {
        Alert alert = new Alert(type, message, ButtonType.OK);
        alert.setTitle(title);
        alert.setHeaderText(null);
        styleDialog(alert);
        alert.showAndWait();
    }

    public static void styleDialog(javafx.scene.control.Dialog<?> dialog) {
        dialog.getDialogPane().getStylesheets()
                .add(Objects.requireNonNull(UiUtils.class.getResource(STYLESHEET)).toExternalForm());
    }

    // ------------------------------------------------------------------ numbers

    /** Restricts a text field to positive decimal numbers with at most two decimals. */
    public static TextFormatter<String> decimalFormatter() {
        return new TextFormatter<>(c -> DECIMAL_INPUT.matcher(c.getControlNewText()).matches() ? c : null);
    }

    /** Restricts a text field to positive numbers with up to four decimals (rates, percentages). */
    public static TextFormatter<String> percentFormatter() {
        return new TextFormatter<>(c -> PERCENT_INPUT.matcher(c.getControlNewText()).matches() ? c : null);
    }

    /** Restricts a text field to positive integers. */
    public static TextFormatter<String> integerFormatter() {
        return new TextFormatter<>(c -> c.getControlNewText().matches("\\d{0,6}") ? c : null);
    }

    /** Parses user input ("12,5" or "12.5"); empty input returns {@code defaultValue}. */
    public static BigDecimal parseAmount(String text, BigDecimal defaultValue) {
        if (text == null || text.isBlank()) return defaultValue;
        return new BigDecimal(text.trim().replace(',', '.'));
    }

    public static String money(BigDecimal amount) {
        return String.format("%,.2f", amount != null ? amount : BigDecimal.ZERO);
    }

    public static String money(BigDecimal amount, Currency currency) {
        return money(amount) + (currency != null ? " " + currency.getCurrencyCode() : "");
    }

    public static String signedMoney(BigDecimal amount) {
        return (amount.signum() > 0 ? "+" : "") + money(amount);
    }

    /** "1 200,00 TND · 50,00 EUR" (or "0,00" when the map is empty). */
    public static String moneyByCurrency(Map<Currency, BigDecimal> amounts) {
        if (amounts.isEmpty()) return money(BigDecimal.ZERO);
        return amounts.entrySet().stream()
                .sorted(Map.Entry.comparingByKey((a, b) -> a.getCurrencyCode().compareTo(b.getCurrencyCode())))
                .map(e -> money(e.getValue(), e.getKey()))
                .collect(Collectors.joining("  ·  "));
    }

    /** Sums a value per currency of the transaction's account. */
    public static Map<Currency, BigDecimal> sumByCurrency(List<Transaction> transactions,
                                                         Map<String, Account> accountsById,
                                                         Function<Transaction, BigDecimal> value) {
        Map<Currency, BigDecimal> result = new TreeMap<>((a, b) -> a.getCurrencyCode().compareTo(b.getCurrencyCode()));
        for (Transaction t : transactions) {
            Account a = accountsById.get(t.getAccountId());
            if (a == null) continue;
            result.merge(a.getCurrency(), value.apply(t), BigDecimal::add);
        }
        return result;
    }

    // ------------------------------------------------------------------ combo boxes

    /** Shows accounts as "Name — 1 234,56 TND" in a combo box. */
    public static StringConverter<Account> accountConverter() {
        return new StringConverter<>() {
            @Override
            public String toString(Account a) {
                return a == null ? "" : a.getAccountName() + " — " + money(a.getBalance(), a.getCurrency());
            }

            @Override
            public Account fromString(String s) {
                return null;
            }
        };
    }

    public static <T> ListCell<T> simpleCell(Function<T, String> text) {
        return new ListCell<>() {
            @Override
            protected void updateItem(T item, boolean empty) {
                super.updateItem(item, empty);
                setText(empty || item == null ? null : text.apply(item));
            }
        };
    }
}
