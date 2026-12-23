package com.jkservice.invoice.repository;

import com.jkservice.invoice.entity.InvoiceSequenceEntity;
import com.jkservice.invoice.entity.InvoiceSequenceId;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

@Repository
public interface InvoiceSequenceRepository
    extends JpaRepository<InvoiceSequenceEntity, InvoiceSequenceId> {

  @Modifying
  @Query(
      value =
          """
          INSERT INTO invoice_sequences (
              business_id,
              financial_year,
              last_sequence
          )
          VALUES (
              :businessId,
              :financialYear,
              1
          )
          ON DUPLICATE KEY UPDATE
              last_sequence = last_sequence + 1
          """,
      nativeQuery = true)
  void allocateNextSequence(
      @Param("businessId") Long businessId, @Param("financialYear") String financialYear);

  @Query(
      value =
          """
          SELECT last_sequence
          FROM invoice_sequences
          WHERE business_id = :businessId
            AND financial_year = :financialYear
          """,
      nativeQuery = true)
  Long findCurrentSequence(
      @Param("businessId") Long businessId, @Param("financialYear") String financialYear);
}
