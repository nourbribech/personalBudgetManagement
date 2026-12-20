package com.example.gestion.Analysis;

import com.example.gestion.transaction.Transaction;

import java.io.BufferedWriter;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Map;

/** Writes analysis results and transaction lists to CSV files (UTF-8, ';' separated for Excel). */
public class AnalysisExporter {

    private static final DateTimeFormatter DATE_FORMAT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");

    public void exportAnalysisResult(AnalysisResult result, String filePath) throws IOException {
        export(result, List.of(), Path.of(filePath));
    }

    /** Writes a summary section, the spending by category and the detailed transactions. */
    public void export(AnalysisResult result, List<Transaction> transactions, Path file) throws IOException {
        try (BufferedWriter w = Files.newBufferedWriter(file, StandardCharsets.UTF_8)) {
            w.write('\uFEFF'); // BOM so that Excel detects UTF-8
            if (result != null) {
                w.write("Résumé\n");
                w.write("Revenus totaux;" + result.totalIncome() + "\n");
                w.write("Dépenses totales;" + result.totalExpense() + "\n");
                w.write("Solde net;" + result.netBalance() + "\n\n");
                w.write("Catégorie;Dépenses\n");
                for (Map.Entry<String, ?> e : result.spendingByCategory().entrySet()) {
                    w.write(csv(e.getKey()) + ";" + e.getValue() + "\n");
                }
                w.write("\n");
            }
            writeTransactions(w, transactions);
        }
    }

    public void exportTransactions(List<Transaction> transactions, Path file) throws IOException {
        try (BufferedWriter w = Files.newBufferedWriter(file, StandardCharsets.UTF_8)) {
            w.write('\uFEFF');
            writeTransactions(w, transactions);
        }
    }

    private void writeTransactions(BufferedWriter w, List<Transaction> transactions) throws IOException {
        if (transactions == null || transactions.isEmpty()) return;
        w.write("Date;Description;Catégorie;Type;Montant;Statut;Compte;Tags;Notes\n");
        for (Transaction t : transactions) {
            w.write(String.join(";",
                    t.getDate() != null ? t.getDate().format(DATE_FORMAT) : "",
                    csv(t.getDescription()),
                    csv(t.getCategory() != null ? t.getCategory().getDisplayName() : ""),
                    t.getType(),
                    t.getAmount().toPlainString(),
                    t.getStatus() != null ? t.getStatus().getDisplayName() : "",
                    csv(t.getAccountId()),
                    csv(t.getTagsAsString()),
                    csv(t.getNotes())));
            w.write("\n");
        }
    }

    private static String csv(String value) {
        if (value == null) return "";
        String v = value.replace("\r", " ").replace("\n", " ");
        if (v.contains(";") || v.contains("\"")) {
            v = "\"" + v.replace("\"", "\"\"") + "\"";
        }
        return v;
    }
}
