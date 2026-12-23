package com.jkservice.invoice.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;
import java.io.Serializable;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
@EqualsAndHashCode
@Embeddable
public class InvoiceSequenceId implements Serializable {

  @Column(name = "business_id", nullable = false)
  private Long businessId;

  @Column(name = "financial_year", nullable = false, length = 9)
  private String financialYear;

  public InvoiceSequenceId(Long businessId, String financialYear) {
    this.businessId = businessId;
    this.financialYear = financialYear;
  }
}
