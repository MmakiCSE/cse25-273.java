package com.bank.view;

import java.awt.Component;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.event.ActionListener;
import java.util.Arrays;
import java.util.List;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.SwingUtilities;

import com.bank.controller.AccountController;
import com.bank.controller.LoginController;
import com.bank.dao.CustomerDAO;
import com.bank.dao.DatabaseConnection;
import com.bank.dao.ReportDAO;
import com.bank.model.Account;
import com.bank.model.Customer;

/**
 * Boundary class (GUI). Collects input and shows results.
 * All business rules live in the controllers and model classes.
 */
public class BankingGUI extends JFrame {

    private static final double INVESTMENT_MINIMUM = 500.00;
    private static final String BRANCH = "Gaborone Main";

    private final CustomerDAO customerDAO = new CustomerDAO();
    private final LoginController loginController = new LoginController();
    private final AccountController accountController = new AccountController();
    private final ReportDAO reportDAO = new ReportDAO();

    private Customer customer;

    private JComboBox<String> customerTypeBox;
    private JTextField firstName;
    private JTextField surname;
    private JTextField address;
    private JTextField username;
    private JPasswordField password;

    private JComboBox<String> accountTypeBox;
    private JTextField employerName;
    private JTextField employerAddress;
    private JTextField amount;

    private JTextArea output;

    public BankingGUI() {
        super("Banking System");
        setDefaultCloseOperation(EXIT_ON_CLOSE);
        setSize(500, 760);
        setLocationRelativeTo(null);

        JPanel form = new JPanel();
        form.setLayout(new BoxLayout(form, BoxLayout.Y_AXIS));
        form.setBorder(BorderFactory.createEmptyBorder(10, 12, 10, 12));

        JLabel title = new JLabel("BANKING SYSTEM");
        title.setFont(new Font("Arial", Font.BOLD, 22));
        addRow(form, title);

        // 1. Customer
        addRow(form, header("1. Customer"));
        customerTypeBox = new JComboBox<>(new String[]{"Individual", "Company"});
        addRow(form, customerTypeBox);
        firstName = field("First Name (or Company Name)");
        addRow(form, firstName);
        surname = field("Surname (or Registration Number)");
        addRow(form, surname);
        address = field("Address");
        addRow(form, address);
        username = field("Username");
        addRow(form, username);
        password = new JPasswordField();
        password.setBorder(BorderFactory.createTitledBorder("Password"));
        addRow(form, password);
        addRow(form, button("Register Customer", e -> registerCustomer()));
        addRow(form, button("Log In (existing customer)", e -> logIn()));

        // 2. Accounts
        addRow(form, header("2. Accounts"));
        accountTypeBox = new JComboBox<>(new String[]{"Savings", "Investment", "Cheque"});
        addRow(form, accountTypeBox);
        employerName = field("Employer / Company Name (Cheque only)");
        addRow(form, employerName);
        employerAddress = field("Employer Address (Cheque only)");
        addRow(form, employerAddress);
        addRow(form, button("Open Account (opening deposit from Amount box)", e -> openAccount()));

        // 3. Transactions
        addRow(form, header("3. Transactions"));
        amount = field("Amount (BWP)");
        addRow(form, amount);
        addRow(form, button("Deposit", e -> deposit()));
        addRow(form, button("Withdraw", e -> withdraw()));
        addRow(form, button("Pay Monthly Interest", e -> payInterest()));
        addRow(form, button("Show Balances & History", e -> showHistory()));

        // Output
        addRow(form, header("Result"));
        output = new JTextArea(10, 40);
        output.setEditable(false);
        output.setLineWrap(true);
        output.setWrapStyleWord(true);
        JScrollPane outputScroll = new JScrollPane(output);
        outputScroll.setAlignmentX(Component.LEFT_ALIGNMENT);
        outputScroll.setPreferredSize(new Dimension(440, 220));
        outputScroll.setMaximumSize(new Dimension(Integer.MAX_VALUE, 220));
        form.add(outputScroll);

        add(new JScrollPane(form));
    }

    // ---------- Customer actions ----------

    private void registerCustomer() {
        try {
            if (firstName.getText().isBlank() || surname.getText().isBlank()
                    || address.getText().isBlank() || username.getText().isBlank()
                    || password.getPassword().length == 0) {
                throw new IllegalArgumentException("Please complete all customer details.");
            }
            Customer c = new Customer(0,
                    firstName.getText().trim(),
                    surname.getText().trim(),
                    address.getText().trim(),
                    username.getText().trim(),
                    new String(password.getPassword()));
            c.setCustomerType(customerTypeBox.getSelectedIndex() == 1 ? "COMPANY" : "INDIVIDUAL");

            customer = customerDAO.save(c);
            output.setText("Registered " + (customer.isCompany() ? "company" : "customer") + " successfully.\n"
                    + "Customer ID: " + customer.getCustomerId()
                    + "\nName: " + customer.getFullName()
                    + "\nType: " + customer.getCustomerType()
                    + "\nUsername: " + customer.getUsername());
        } catch (Exception ex) {
            output.setText("Registration failed: " + ex.getMessage());
        }
    }

    private void logIn() {
        try {
            customer = loginController.handleLogin(username.getText(), new String(password.getPassword()));
            output.setText("Logged in as " + customer.getFullName()
                    + " (" + customer.getCustomerType() + ")\n"
                    + "Accounts: " + customer.getAccounts().size()
                    + "\n\nUse Show Balances & History to see details.");
        } catch (Exception ex) {
            output.setText("Login failed: " + ex.getMessage());
        }
    }

    // ---------- Account actions ----------

    private void openAccount() {
        if (!requireCustomer()) {
            return;
        }
        try {
            String type = ((String) accountTypeBox.getSelectedItem()).toUpperCase();
            double opening = amount.getText().isBlank() ? 0 : Double.parseDouble(amount.getText().trim());
            if (opening < 0) {
                throw new IllegalArgumentException("Opening amount cannot be negative.");
            }
            if (type.equals("INVESTMENT") && opening < INVESTMENT_MINIMUM) {
                throw new IllegalArgumentException(
                        "An Investment account needs an opening deposit of at least BWP 500.00. "
                        + "Type it in the Amount box.");
            }

            String employer = null;
            String employerAddr = null;
            if (type.equals("CHEQUE")) {
                employer = employerName.getText().trim();
                employerAddr = employerAddress.getText().trim();
                if (employer.isEmpty() || employerAddr.isEmpty()) {
                    throw new IllegalArgumentException(
                            "A Cheque account needs the employer name and address.");
                }
            }

            Account acc = accountController.openAccount(customer, type, opening, BRANCH, employer, employerAddr);
            output.setText("Opened " + type + " account " + acc.getAccountNumber()
                    + "\nOpening balance: BWP " + money(acc.getBalance()));
        } catch (NumberFormatException ex) {
            output.setText("Could not open account: the Amount box must contain a number.");
        } catch (Exception ex) {
            output.setText("Could not open account: " + ex.getMessage());
        }
    }

    private void deposit() {
        Account acc = chooseAccount("Deposit into which account?");
        if (acc == null) {
            return;
        }
        try {
            double value = parseAmount();
            accountController.deposit(acc, value, "Deposit");
            output.setText("Deposited BWP " + money(value) + " into " + acc.getAccountNumber()
                    + "\nNew balance: BWP " + money(acc.getBalance()));
        } catch (Exception ex) {
            output.setText("Deposit failed: " + ex.getMessage());
        }
    }

    private void withdraw() {
        Account acc = chooseAccount("Withdraw from which account?");
        if (acc == null) {
            return;
        }
        try {
            double value = parseAmount();
            if (acc.getAccountType().equalsIgnoreCase("SAVINGS")) {
                output.setText("Withdrawal refused: Savings accounts do not allow withdrawals.");
                return;
            }
            accountController.withdraw(acc, value);
            output.setText("Withdrew BWP " + money(value) + " from " + acc.getAccountNumber()
                    + "\nNew balance: BWP " + money(acc.getBalance()));
        } catch (Exception ex) {
            output.setText("Withdrawal refused: " + ex.getMessage());
        }
    }

    private void payInterest() {
        Account acc = chooseAccount("Pay monthly interest to which account?");
        if (acc == null) {
            return;
        }
        try {
            double interest = accountController.payMonthlyInterest(acc);
            output.setText("Interest paid to " + acc.getAccountNumber()
                    + ": BWP " + money(interest)
                    + "\nNew balance: BWP " + money(acc.getBalance()));
        } catch (Exception ex) {
            output.setText("Interest not paid: " + ex.getMessage());
        }
    }

    private void showHistory() {
        if (!requireCustomer()) {
            return;
        }
        output.setText(reportDAO.buildReport(customer.getCustomerId()));
    }

    // ---------- Helpers ----------

    private boolean requireCustomer() {
        if (customer == null) {
            output.setText("Register or log in first.");
            return false;
        }
        return true;
    }

    private Account chooseAccount(String prompt) {
        if (!requireCustomer()) {
            return null;
        }
        List<Account> accounts = customer.getAccounts();
        if (accounts.isEmpty()) {
            output.setText("This customer has no accounts yet. Open an account first.");
            return null;
        }
        String[] options = new String[accounts.size()];
        for (int i = 0; i < accounts.size(); i++) {
            options[i] = accounts.get(i).getAccountNumber()
                    + " (" + accounts.get(i).getAccountType() + ")";
        }
        String choice = (String) JOptionPane.showInputDialog(this, prompt, "Choose Account",
                JOptionPane.QUESTION_MESSAGE, null, options, options[0]);
        if (choice == null) {
            return null;
        }
        return accounts.get(Arrays.asList(options).indexOf(choice));
    }

    private double parseAmount() {
        String text = amount.getText().trim();
        if (text.isEmpty()) {
            throw new IllegalArgumentException("Type an amount in the Amount box first.");
        }
        double value;
        try {
            value = Double.parseDouble(text);
        } catch (NumberFormatException ex) {
            throw new IllegalArgumentException("The Amount box must contain a number, for example 500.");
        }
        if (value <= 0) {
            throw new IllegalArgumentException("Amount must be more than zero.");
        }
        return value;
    }

    private String money(double value) {
        return String.format("%.2f", value);
    }

    private JTextField field(String label) {
        JTextField f = new JTextField();
        f.setBorder(BorderFactory.createTitledBorder(label));
        return f;
    }

    private JLabel header(String text) {
        JLabel l = new JLabel(text);
        l.setFont(new Font("Arial", Font.BOLD, 14));
        return l;
    }

    private JButton button(String text, ActionListener action) {
        JButton b = new JButton(text);
        b.addActionListener(action);
        return b;
    }

    private void addRow(JPanel panel, JComponent component) {
        component.setAlignmentX(Component.LEFT_ALIGNMENT);
        int height = component.getPreferredSize().height;
        component.setMaximumSize(new Dimension(Integer.MAX_VALUE, height));
        panel.add(component);
        panel.add(Box.createVerticalStrut(8));
    }

    public static void main(String[] args) {
        DatabaseConnection.initializeDatabase();
        SwingUtilities.invokeLater(() -> new BankingGUI().setVisible(true));
    }
}