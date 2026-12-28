package com.jkservice.invoice.service;

import com.jkservice.invoice.dto.request.CreateInvoiceRequest;
import com.jkservice.invoice.dto.response.AvailableInvoiceWorkItemResponse;
import com.jkservice.invoice.dto.response.InvoiceResponse;
import java.util.List;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

public interface InvoiceService {

  InvoiceResponse createInvoice(Long businessId, CreateInvoiceRequest request);

  InvoiceResponse updateInvoice(Long businessId, Long invoiceId, CreateInvoiceRequest request);

  List<AvailableInvoiceWorkItemResponse> getAvailableWorkItems(Long businessId, Long farmerId);

  InvoiceResponse getInvoiceDetails(Long businessId, Long invoiceId);

  Page<InvoiceResponse> getInvoices(
      Long businessId, Long customerId, String status, Pageable pageable);

  InvoiceResponse cancelInvoice(Long businessId, Long invoiceId, String reason);

  InvoiceResponse issueInvoice(Long businessId, Long invoiceId);
}
