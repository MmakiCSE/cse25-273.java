package com.bank.dao;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;

/**
 * Embedded H2 database stored as bankdemo.mv.db in the bank folder.
 * Creates the tables if they are missing and inserts sample records
 * the first time the database is empty.
 */
public class DatabaseConnection {
    private static final String URL = "jdbc:h2:./bankdemo;AUTO_SERVER=TRUE";
    private static final String USER = "sa";
    private static final String PASSWORD = "";

    public static Connection getConnection() throws SQLException {
        return DriverManager.getConnection(URL, USER, PASSWORD);
    }

    public static void initializeDatabase() {
        String createCustomers = """
            CREATE TABLE IF NOT EXISTS customers (
                customer_id INT AUTO_INCREMENT PRIMARY KEY,
                firstname VARCHAR(100) NOT NULL,
                surname VARCHAR(100) NOT NULL,
                address VARCHAR(255) NOT NULL,
                username VARCHAR(50) UNIQUE NOT NULL,
                password VARCHAR(100) NOT NULL,
                customer_type VARCHAR(20) NOT NULL DEFAULT 'INDIVIDUAL'
            )
            """;

        String createAccounts = """
            CREATE TABLE IF NOT EXISTS accounts (
                account_number VARCHAR(30) PRIMARY KEY,
                customer_id INT NOT NULL,
                account_type VARCHAR(20) NOT NULL,
                balance DOUBLE NOT NULL,
                branch VARCHAR(100) NOT NULL,
                company_name VARCHAR(150),
                company_address VARCHAR(255),
                FOREIGN KEY (customer_id) REFERENCES customers(customer_id)
            )
            """;

        String createTransactions = """
            CREATE TABLE IF NOT EXISTS transactions (
                transaction_id INT AUTO_INCREMENT PRIMARY KEY,
                account_number VARCHAR(30) NOT NULL,
                type VARCHAR(20) NOT NULL,
                amount DOUBLE NOT NULL,
                description VARCHAR(255),
                timestamp TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
                FOREIGN KEY (account_number) REFERENCES accounts(account_number)
            )
            """;

        try (Connection conn = getConnection(); Statement stmt = conn.createStatement()) {
            stmt.execute(createCustomers);
            stmt.execute(createAccounts);
            stmt.execute(createTransactions);

            try (ResultSet rs = stmt.executeQuery("SELECT COUNT(*) FROM customers")) {
                if (rs.next() && rs.getInt(1) == 0) {
                    seedSampleRecords(stmt);
                }
            }
        } catch (SQLException e) {
            throw new RuntimeException("Failed to initialize database: " + e.getMessage(), e);
        }
    }

    private static void seedSampleRecords(Statement stmt) throws SQLException {
        // 3 sample customers
        stmt.execute("INSERT INTO customers (firstname, surname, address, username, password) VALUES " +
                "('Thabo', 'Molefe', 'Plot 123, Gaborone', 'thabo', 'pass123')," +
                "('Kabo', 'Seretse', 'Plot 456, Francistown', 'kabo', 'pass123')," +
                "('Lesego', 'Khumalo', 'Plot 789, Maun', 'lesego', 'pass123')");

        // 4 sample accounts
        stmt.execute("INSERT INTO accounts VALUES " +
                "('SAV-1001', 1, 'SAVINGS', 2500.00, 'Gaborone Main', NULL, NULL)," +
                "('INV-1002', 1, 'INVESTMENT', 1500.00, 'Gaborone Main', NULL, NULL)," +
                "('CHQ-1003', 1, 'CHEQUE', 8200.00, 'Gaborone Main', 'Botswana Power Corp', 'Motlakase House, Gaborone')," +
                "('SAV-2001', 2, 'SAVINGS', 4000.00, 'Francistown Branch', NULL, NULL)");

        // 3 sample transactions
        stmt.execute("INSERT INTO transactions (account_number, type, amount, description) VALUES " +
                "('SAV-1001', 'DEPOSIT', 2500.00, 'Opening Savings Deposit')," +
                "('INV-1002', 'DEPOSIT', 1500.00, 'Opening Investment Deposit')," +
                "('CHQ-1003', 'DEPOSIT', 8200.00, 'Monthly Salary Credit')");
    }
}