package com.checkout.payment.gateway.service;

import com.checkout.payment.gateway.client.BankClient;
import com.checkout.payment.gateway.enums.PaymentStatus;
import com.checkout.payment.gateway.exception.EventProcessingException;
import com.checkout.payment.gateway.model.BankPaymentRequest;
import com.checkout.payment.gateway.model.BankPaymentResponse;
import com.checkout.payment.gateway.model.GetPaymentResponse;
import com.checkout.payment.gateway.model.PostPaymentRequest;
import com.checkout.payment.gateway.model.PostPaymentResponse;
import com.checkout.payment.gateway.repository.PaymentsRepository;
import java.time.YearMonth;
import java.util.Set;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

@Service
public class PaymentGatewayService {

  private static final Logger LOG = LoggerFactory.getLogger(PaymentGatewayService.class);
  private static final Set<String> SUPPORTED_CURRENCIES = Set.of("USD", "GBP", "EUR");

  private final PaymentsRepository paymentsRepository;
  private final BankClient bankClient;

  public PaymentGatewayService(PaymentsRepository paymentsRepository, BankClient bankClient) {
    this.paymentsRepository = paymentsRepository;
    this.bankClient = bankClient;
  }

  public GetPaymentResponse getPaymentById(UUID id) {
    LOG.debug("Requesting access to payment with ID {}", id);
    PostPaymentResponse stored = paymentsRepository.get(id)
        .orElseThrow(() -> new EventProcessingException("Invalid ID"));

    GetPaymentResponse response = new GetPaymentResponse();
    response.setId(stored.getId());
    response.setStatus(stored.getStatus());
    response.setCardNumberLastFour(stored.getCardNumberLastFour());
    response.setExpiryMonth(stored.getExpiryMonth());
    response.setExpiryYear(stored.getExpiryYear());
    response.setCurrency(stored.getCurrency());
    response.setAmount(stored.getAmount());
    return response;
  }

  public PostPaymentResponse processPayment(PostPaymentRequest request) {
    LOG.info("Processing payment request: {}", request);

    if (!isValid(request)) {
      LOG.warn("Payment request rejected due to validation failure");
      PostPaymentResponse response = new PostPaymentResponse();
      response.setStatus(PaymentStatus.REJECTED);
      return response;
    }

    BankPaymentRequest bankRequest = new BankPaymentRequest(
        request.getCardNumber(),
        String.format("%02d/%d", request.getExpiryMonth(), request.getExpiryYear()),
        request.getCurrency(),
        request.getAmount(),
        request.getCvv()
    );

    BankPaymentResponse bankResponse = bankClient.processPayment(bankRequest);

    PostPaymentResponse response = new PostPaymentResponse();
    response.setId(UUID.randomUUID());
    response.setStatus(
        bankResponse.isAuthorized() ? PaymentStatus.AUTHORIZED : PaymentStatus.DECLINED);
    response.setCardNumberLastFour(
        Integer.parseInt(request.getCardNumber().substring(request.getCardNumber().length() - 4)));
    response.setExpiryMonth(request.getExpiryMonth());
    response.setExpiryYear(request.getExpiryYear());
    response.setCurrency(request.getCurrency());
    response.setAmount(request.getAmount());

    paymentsRepository.add(response);
    LOG.info("Payment processed with ID {} and status {}", response.getId(), response.getStatus());

    return response;
  }

  private boolean isValid(PostPaymentRequest request) {
    return isValidCardNumber(request.getCardNumber())
        && isValidExpiryDate(request.getExpiryMonth(), request.getExpiryYear())
        && isValidCurrency(request.getCurrency())
        && isValidAmount(request.getAmount())
        && isValidCvv(request.getCvv());
  }

  private boolean isValidCardNumber(String cardNumber) {
    if (cardNumber == null || cardNumber.isEmpty()) {
      return false;
    }
    if (cardNumber.length() < 14 || cardNumber.length() > 19) {
      return false;
    }
    return cardNumber.chars().allMatch(Character::isDigit);
  }

  private boolean isValidExpiryDate(int month, int year) {
    if (month < 1 || month > 12) {
      return false;
    }
    YearMonth expiry = YearMonth.of(year, month);
    YearMonth now = YearMonth.now();
    return !expiry.isBefore(now);
  }

  private boolean isValidCurrency(String currency) {
    if (currency == null || currency.length() != 3) {
      return false;
    }
    return SUPPORTED_CURRENCIES.contains(currency);
  }

  private boolean isValidAmount(int amount) {
    return amount > 0;
  }

  private boolean isValidCvv(String cvv) {
    if (cvv == null || cvv.isEmpty()) {
      return false;
    }
    if (cvv.length() < 3 || cvv.length() > 4) {
      return false;
    }
    return cvv.chars().allMatch(Character::isDigit);
  }
}
