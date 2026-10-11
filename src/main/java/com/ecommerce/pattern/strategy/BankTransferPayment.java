package com.ecommerce.pattern.strategy;

/**
 * BankTransferPayment - Concrete Strategy 3
 */
public class BankTransferPayment implements PaymentStrategy {
    private String bankAccount;
    private String bankName;

    public BankTransferPayment(String bankAccount, String bankName) {
        this.bankAccount = bankAccount;
        this.bankName = bankName;
    }

    @Override
    public boolean pay(double amount) {
        if (amount <= 0) {
            System.out.println("Invalid amount.");
            return false;
        }
        System.out.println("Paid $" + amount + " via Bank Transfer from " + bankName);
        return true;
    }

    @Override
    public String getPaymentMethod() {
        return "Bank Transfer";
    }
}
