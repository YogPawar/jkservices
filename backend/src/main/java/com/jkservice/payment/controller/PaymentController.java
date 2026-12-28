package com.jkservice.payment.controller;

import com.jkservice.payment.dto.request.AllocatePaymentRequest;
import com.jkservice.payment.dto.request.RecordPaymentRequest;
import com.jkservice.payment.dto.request.ReversePaymentRequest;
import com.jkservice.payment.dto.response.PaymentAllocationResponse;
import com.jkservice.payment.dto.response.PaymentResponse;
import com.jkservice.payment.dto.response.PaymentReversalResponse;
import com.jkservice.payment.dto.response.PaymentSummaryResponse;
import com.jkservice.payment.service.PaymentService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Positive;
import lombok.RequiredArgsConstructor;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/businesses/{businessId}/customers/{customerId}/payments")
@RequiredArgsConstructor
@Validated
@Tag(name = "Payments", description = "APIs for recording and retrieving customer payments.")
public class PaymentController {

  private final PaymentService paymentService;

  @PostMapping
  @Operation(
      summary = "Record customer payment",
      description =
          """
          Records an actual payment received from a customer.
          The payment is independent of invoice allocation and can
          be allocated to one or more invoices later.
          """)
  @ApiResponse(
      responseCode = "201",
      description = "Payment recorded successfully.",
      content = @Content(schema = @Schema(implementation = PaymentResponse.class)))
  @ApiResponse(responseCode = "400", description = "Invalid payment request.")
  @ApiResponse(responseCode = "403", description = "Access denied.")
  @ApiResponse(responseCode = "404", description = "Business or customer not found.")
  @ApiResponse(responseCode = "409", description = "Idempotency conflict.")
  public ResponseEntity<PaymentResponse> recordPayment(
      @Parameter(description = "Business identifier.", example = "1") @PathVariable @Positive
          Long businessId,
      @Parameter(description = "Customer identifier.", example = "25") @PathVariable @Positive
          Long customerId,
      @Valid @RequestBody RecordPaymentRequest request) {

    PaymentResponse response = paymentService.recordPayment(businessId, customerId, request);

    return ResponseEntity.status(HttpStatus.CREATED).body(response);
  }

  @GetMapping
  @Operation(
      summary = "Get customer payment history",
      description =
          """
          Returns paginated payment history for a customer.
          Supports page, size and sort query parameters.
          Page numbering is zero-based.
          """)
  @ApiResponse(responseCode = "200", description = "Payment history retrieved successfully.")
  @ApiResponse(responseCode = "400", description = "Invalid pagination parameters.")
  @ApiResponse(responseCode = "403", description = "Access denied.")
  public ResponseEntity<Page<PaymentResponse>> getPayments(
      @Parameter(description = "Business identifier.", example = "1") @PathVariable @Positive
          Long businessId,
      @Parameter(description = "Customer identifier.", example = "25") @PathVariable @Positive
          Long customerId,
      @Parameter(description = "Zero-based page number.", example = "0")
          @RequestParam(name = "page", defaultValue = "0")
          @Min(0)
          Integer pageNumber,
      @ParameterObject
          @PageableDefault(size = 20, sort = "paymentDate", direction = Sort.Direction.DESC)
          Pageable pageable) {

    return ResponseEntity.ok(paymentService.getPayments(businessId, customerId, pageable));
  }

  @GetMapping("/{paymentId}/summary")
  @Operation(
      summary = "Get payment financial summary",
      description =
          """
          Returns the total received, net allocated, available and
          net reversed amounts for a payment.
          """)
  @ApiResponse(
      responseCode = "200",
      description = "Payment summary retrieved successfully.",
      content = @Content(schema = @Schema(implementation = PaymentSummaryResponse.class)))
  @ApiResponse(responseCode = "403", description = "Access denied.")
  @ApiResponse(responseCode = "404", description = "Payment not found.")
  public ResponseEntity<PaymentSummaryResponse> getPaymentSummary(
      @Parameter(description = "Business identifier.", example = "1") @PathVariable @Positive
          Long businessId,
      @Parameter(description = "Customer identifier.", example = "25") @PathVariable @Positive
          Long customerId,
      @Parameter(description = "Payment identifier.", example = "101") @PathVariable @Positive
          Long paymentId) {

    return ResponseEntity.ok(paymentService.getPaymentSummary(businessId, customerId, paymentId));
  }

  @PostMapping("/{paymentId}/allocations")
  @Operation(
      summary = "Allocate payment to invoice",
      description =
          """
          Allocates an amount from an existing customer payment
          to an invoice belonging to the same business and customer.

          Supports partial allocations and idempotent requests.
          The allocation cannot exceed the available payment balance
          or the invoice's outstanding balance.
          """)
  @ApiResponse(
      responseCode = "201",
      description = "Payment allocated successfully.",
      content = @Content(schema = @Schema(implementation = PaymentAllocationResponse.class)))
  @ApiResponse(responseCode = "400", description = "Invalid allocation request.")
  @ApiResponse(responseCode = "403", description = "Access denied.")
  @ApiResponse(responseCode = "404", description = "Payment or invoice not found.")
  @ApiResponse(responseCode = "409", description = "Insufficient balance or idempotency conflict.")
  public ResponseEntity<PaymentAllocationResponse> allocatePayment(
      @Parameter(description = "Business identifier.", example = "1") @PathVariable @Positive
          Long businessId,
      @Parameter(description = "Customer identifier.", example = "25") @PathVariable @Positive
          Long customerId,
      @Parameter(description = "Payment identifier.", example = "101") @PathVariable @Positive
          Long paymentId,
      @Valid @RequestBody AllocatePaymentRequest request) {

    PaymentAllocationResponse response =
        paymentService.allocatePayment(businessId, customerId, paymentId, request);

    return ResponseEntity.status(HttpStatus.CREATED).body(response);
  }

  @PostMapping("/{paymentId}/reversals")
  @Operation(
      summary = "Reverse customer payment",
      description =
          """
          Records a full or partial reversal of an existing customer payment.
          The reversal cannot exceed the payment's available unallocated balance.
          Supports idempotent requests.
          """)
  @ApiResponse(
      responseCode = "201",
      description = "Payment reversed successfully.",
      content = @Content(schema = @Schema(implementation = PaymentReversalResponse.class)))
  @ApiResponse(responseCode = "400", description = "Invalid reversal request.")
  @ApiResponse(responseCode = "403", description = "Access denied.")
  @ApiResponse(responseCode = "404", description = "Payment not found.")
  @ApiResponse(
      responseCode = "409",
      description = "Insufficient available balance or idempotency conflict.")
  public ResponseEntity<PaymentReversalResponse> reversePayment(
      @Parameter(description = "Business identifier.", example = "1") @PathVariable @Positive
          Long businessId,
      @Parameter(description = "Customer identifier.", example = "25") @PathVariable @Positive
          Long customerId,
      @Parameter(description = "Payment identifier.", example = "101") @PathVariable @Positive
          Long paymentId,
      @Valid @RequestBody ReversePaymentRequest request) {

    PaymentReversalResponse response =
        paymentService.reversePayment(businessId, customerId, paymentId, request);

    return ResponseEntity.status(HttpStatus.CREATED).body(response);
  }
}
