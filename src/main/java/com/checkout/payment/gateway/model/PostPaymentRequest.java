package com.checkout.payment.gateway.model;

import com.fasterxml.jackson.annotation.JsonProperty;
import io.swagger.v3.oas.annotations.media.Schema;
import java.io.Serializable;

public class PostPaymentRequest implements Serializable {

  @JsonProperty("card_number")
  @Schema(example = "2222405343248877", description = "Full card number, 14-19 numeric characters")
  private String cardNumber;
  @JsonProperty("expiry_month")
  @Schema(example = "4", description = "Card expiry month, 1-12")
  private int expiryMonth;
  @JsonProperty("expiry_year")
  @Schema(example = "2026", description = "Card expiry year, must not be in the past")
  private int expiryYear;
  @Schema(example = "GBP", description = "ISO 4217 currency code (USD, GBP, EUR)")
  private String currency;
  @Schema(example = "100", description = "Amount in minor currency units (e.g. 100 = 1.00)")
  private int amount;
  @Schema(example = "123", description = "Card CVV, 3-4 numeric characters")
  private String cvv;

  public String getCardNumber() {
    return cardNumber;
  }

  public void setCardNumber(String cardNumber) {
    this.cardNumber = cardNumber;
  }

  public int getExpiryMonth() {
    return expiryMonth;
  }

  public void setExpiryMonth(int expiryMonth) {
    this.expiryMonth = expiryMonth;
  }

  public int getExpiryYear() {
    return expiryYear;
  }

  public void setExpiryYear(int expiryYear) {
    this.expiryYear = expiryYear;
  }

  public String getCurrency() {
    return currency;
  }

  public void setCurrency(String currency) {
    this.currency = currency;
  }

  public int getAmount() {
    return amount;
  }

  public void setAmount(int amount) {
    this.amount = amount;
  }

  public String getCvv() {
    return cvv;
  }

  public void setCvv(String cvv) {
    this.cvv = cvv;
  }

  @Override
  public String toString() {
    String maskedCard = cardNumber != null && cardNumber.length() >= 4
        ? "****" + cardNumber.substring(cardNumber.length() - 4)
        : "****";
    return "PostPaymentRequest{" +
        "cardNumber='" + maskedCard + '\'' +
        ", expiryMonth=" + expiryMonth +
        ", expiryYear=" + expiryYear +
        ", currency='" + currency + '\'' +
        ", amount=" + amount +
        ", cvv='***'" +
        '}';
  }
}
