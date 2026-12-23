package com.jkservice.invoice.service;

import com.jkservice.invoice.repository.InvoiceSequenceRepository;
import java.time.LocalDate;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
public class InvoiceNumberGenerator {

  private static final String INVOICE_PREFIX = "INV";

  private final InvoiceSequenceRepository invoiceSequenceRepository;

  public InvoiceNumberGenerator(InvoiceSequenceRepository invoiceSequenceRepository) {
    this.invoiceSequenceRepository = invoiceSequenceRepository;
  }

  @Transactional
  public String generate(Long businessId, LocalDate invoiceDate) {

    if (businessId == null) {
      throw new IllegalArgumentException("Business ID is required");
    }

    if (invoiceDate == null) {
      throw new IllegalArgumentException("Invoice date is required");
    }

    String financialYear = getFinancialYear(invoiceDate);

    invoiceSequenceRepository.allocateNextSequence(businessId, financialYear);

    Long sequence = invoiceSequenceRepository.findCurrentSequence(businessId, financialYear);

    if (sequence == null) {
      throw new IllegalStateException("Unable to generate invoice number");
    }

    return "%s/%s/%06d".formatted(INVOICE_PREFIX, financialYear, sequence);
  }

  private String getFinancialYear(LocalDate date) {

    int startYear = date.getMonthValue() >= 4 ? date.getYear() : date.getYear() - 1;

    int endYear = startYear + 1;

    return "%d-%02d".formatted(startYear, endYear % 100);
  }
}
