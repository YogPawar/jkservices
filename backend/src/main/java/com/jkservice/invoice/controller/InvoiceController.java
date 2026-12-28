
package com.jkservice.invoice.controller;

import com.jkservice.invoice.dto.request.CancelInvoiceRequest;
import com.jkservice.invoice.dto.request.CreateInvoiceRequest;
import com.jkservice.invoice.dto.response.AvailableInvoiceWorkItemResponse;
import com.jkservice.invoice.dto.response.InvoiceResponse;
import com.jkservice.invoice.service.InvoiceService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.PositiveOrZero;
import java.util.List;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

@RestController
@Validated
@RequestMapping("/api/v1/businesses/{businessId}/invoices")
@Tag(name = "Invoices", description = "Invoice creation and management APIs")
public class InvoiceController {

  private final InvoiceService invoiceService;

  public InvoiceController(InvoiceService invoiceService) {
    this.invoiceService = invoiceService;
  }

  @PostMapping
  @Operation(
          summary = "Create an invoice",
          description =
                  """
                  Creates an invoice for a farmer/customer using selected uninvoiced
                  work items and optional manual invoice items.
                  """)
  public ResponseEntity<InvoiceResponse> createInvoice(
          @PathVariable @Positive Long businessId,
          @Valid @RequestBody CreateInvoiceRequest request) {

    InvoiceResponse response = invoiceService.createInvoice(businessId, request);

    return ResponseEntity.status(HttpStatus.CREATED).body(response);
  }

  @PutMapping("/{invoiceId}")
  @Operation(
          summary = "Update a draft invoice",
          description =
                  """
                  Updates a draft invoice, including its selected work items,
                  manual items, dates, notes and financial adjustments.
                  Only DRAFT invoices can be updated.
                  """)
  public ResponseEntity<InvoiceResponse> updateInvoice(
          @PathVariable @Positive Long businessId,
          @PathVariable @Positive Long invoiceId,
          @Valid @RequestBody CreateInvoiceRequest request) {

    InvoiceResponse response = invoiceService.updateInvoice(businessId, invoiceId, request);

    return ResponseEntity.ok(response);
  }

  @GetMapping("/available-work-items")
  @Operation(
          summary = "Get available invoice work items",
          description = "Returns uninvoiced work items for a farmer in the selected business.")
  public ResponseEntity<List<AvailableInvoiceWorkItemResponse>> getAvailableWorkItems(
          @PathVariable @Positive Long businessId,
          @RequestParam @Positive Long farmerId) {

    return ResponseEntity.ok(invoiceService.getAvailableWorkItems(businessId, farmerId));
  }

  @GetMapping("/{invoiceId}")
  @Operation(
          summary = "Get invoice details",
          description = "Returns invoice details, customer snapshots, line items and payment totals.")
  public ResponseEntity<InvoiceResponse> getInvoiceDetails(
          @PathVariable @Positive Long businessId,
          @PathVariable @Positive Long invoiceId) {

    return ResponseEntity.ok(invoiceService.getInvoiceDetails(businessId, invoiceId));
  }

  @GetMapping
  @Operation(
          summary = "Get invoices",
          description =
                  "Returns paginated invoices for a business with optional customer and status filters.")
  public ResponseEntity<Page<InvoiceResponse>> getInvoices(
          @PathVariable @Positive Long businessId,
          @RequestParam(required = false) @Positive Long customerId,
          @RequestParam(required = false) String status,
          @RequestParam(defaultValue = "0") @PositiveOrZero int page,
          @RequestParam(defaultValue = "10") @Positive @Max(100) int size) {

    Pageable pageable = PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "createdAt"));

    return ResponseEntity.ok(
            invoiceService.getInvoices(businessId, customerId, status, pageable));
  }

  @PostMapping("/{invoiceId}/issue")
  @Operation(
          summary = "Issue an invoice",
          description =
                  """
                  Converts a DRAFT invoice into an ISSUED invoice.
                  Only draft invoices containing at least one item can be issued.
                  """)
  public ResponseEntity<InvoiceResponse> issueInvoice(
          @PathVariable @Positive Long businessId,
          @PathVariable @Positive Long invoiceId) {

    InvoiceResponse response = invoiceService.issueInvoice(businessId, invoiceId);

    return ResponseEntity.ok(response);
  }

  @PatchMapping("/{invoiceId}/cancel")
  @Operation(
          summary = "Cancel an invoice",
          description =
                  """
                  Cancels a DRAFT or ISSUED invoice.
                  Optionally accepts a cancellation reason.
                  PARTIALLY_PAID and PAID invoices cannot be cancelled directly.
                  """)
  public ResponseEntity<InvoiceResponse> cancelInvoice(
          @PathVariable @Positive Long businessId,
          @PathVariable @Positive Long invoiceId,
          @Valid @RequestBody(required = false) CancelInvoiceRequest request) {

    String reason = request == null ? null : request.reason();

    InvoiceResponse response = invoiceService.cancelInvoice(businessId, invoiceId, reason);

    return ResponseEntity.ok(response);
  }
}
