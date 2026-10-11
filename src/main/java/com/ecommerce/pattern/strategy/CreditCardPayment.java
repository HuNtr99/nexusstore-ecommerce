package com.ecommerce.pattern.strategy;

/**
 * CreditCardPayment - Concrete Strategy 1
 * Implements PaymentStrategy for credit card transactions
 */
public class CreditCardPayment implements PaymentStrategy {
    private String cardNumber;
    private String expiryDate;
    private String cvv;

    public CreditCardPayment(String cardNumber, String expiryDate, String cvv) {
        this.cardNumber = cardNumber;
        this.expiryDate = expiryDate;
        this.cvv = cvv;
    }

    @Override
    public boolean pay(double amount) {
        if (amount <= 0) {
            System.out.println("Invalid amount.");
            return false;
        }
        // Mask card for security
        String maskedCard = "****" + cardNumber.substring(cardNumber.length() - 4);
        System.out.println("Paid $" + amount + " using Credit Card " + maskedCard);
        return true;
    }

    @Override
    public String getPaymentMethod() {
        return "Credit Card";
    }
}
