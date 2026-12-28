package com.jkservice.payment.service;

import com.jkservice.payment.dto.request.AllocatePaymentRequest;
import com.jkservice.payment.dto.request.RecordPaymentRequest;
import com.jkservice.payment.dto.request.ReversePaymentRequest;
import com.jkservice.payment.dto.response.PaymentAllocationResponse;
import com.jkservice.payment.dto.response.PaymentResponse;
import com.jkservice.payment.dto.response.PaymentReversalResponse;
import com.jkservice.payment.dto.response.PaymentSummaryResponse;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

public interface PaymentService {

  PaymentResponse recordPayment(Long businessId, Long customerId, RecordPaymentRequest request);

  Page<PaymentResponse> getPayments(Long businessId, Long customerId, Pageable pageable);

  PaymentResponse getPayment(Long businessId, Long customerId, Long paymentId);

  PaymentSummaryResponse getPaymentSummary(Long businessId, Long customerId, Long paymentId);

  PaymentAllocationResponse allocatePayment(
      Long businessId, Long customerId, Long paymentId, AllocatePaymentRequest request);

  PaymentReversalResponse reversePayment(
      Long businessId, Long customerId, Long paymentId, ReversePaymentRequest request);
}
