package com.jkservice.invoice.entity;

import jakarta.persistence.Column;
import jakarta.persistence.EmbeddedId;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
@Entity
@Table(name = "invoice_sequences")
public class InvoiceSequenceEntity {

  @EmbeddedId private InvoiceSequenceId id;

  @Column(name = "last_sequence", nullable = false)
  private Long lastSequence = 0L;
}
