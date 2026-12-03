package com.bank.dao;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;

/**
 * Reads balances and transaction history for a customer's accounts.
 */
public class ReportDAO {

    public String buildReport(int customerId) {
        StringBuilder report = new StringBuilder();
        String accountSql =
            "SELECT account_number, account_type, balance, branch FROM accounts WHERE customer_id = ?";

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(accountSql)) {
            ps.setInt(1, customerId);
            try (ResultSet rs = ps.executeQuery()) {
                boolean hasAccounts = false;
                while (rs.next()) {
                    hasAccounts = true;
                    String accNum = rs.getString("account_number");
                    report.append(rs.getString("account_type"))
                          .append("  ").append(accNum)
                          .append("\n   Balance: BWP ")
                          .append(String.format("%.2f", rs.getDouble("balance")))
                          .append("   Branch: ").append(rs.getString("branch"))
                          .append("\n   Transactions:\n");
                    report.append(buildHistory(accNum));
                    report.append("\n");
                }
                if (!hasAccounts) {
                    return "This customer has no accounts yet.";
                }
            }
        } catch (SQLException e) {
            return "Could not load report: " + e.getMessage();
        }
        return report.toString();
    }

    private String buildHistory(String accountNumber) throws SQLException {
        StringBuilder history = new StringBuilder();
        String sql = "SELECT type, amount, description, timestamp FROM transactions " +
                     "WHERE account_number = ? ORDER BY transaction_id";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, accountNumber);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    history.append("     ")
                           .append(rs.getTimestamp("timestamp"))
                           .append("  ").append(rs.getString("type"))
                           .append("  BWP ").append(String.format("%.2f", rs.getDouble("amount")))
                           .append("  ").append(rs.getString("description"))
                           .append("\n");
                }
            }
        }
        return history.toString();
    }
}