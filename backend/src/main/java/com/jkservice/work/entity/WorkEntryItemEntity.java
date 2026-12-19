
package com.jkservice.work.entity;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
@Entity
@Table(
        name = "work_entry_items",
        uniqueConstraints = {
                @UniqueConstraint(
                        name = "uk_work_entry_item_line",
                        columnNames = {"work_entry_id", "line_number"})
        },
        indexes = {
                @Index(
                        name = "idx_work_entry_items_entry",
                        columnList = "work_entry_id, business_id"),
                @Index(
                        name = "idx_work_entry_items_type",
                        columnList = "business_id, work_type")
        })
public class WorkEntryItemEntity {

  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  @Column(name = "id")
  private Long id;

  @Column(name = "work_entry_id", nullable = false)
  private Long workEntryId;

  @Column(name = "business_id", nullable = false)
  private Long businessId;

  @Column(name = "line_number", nullable = false, columnDefinition = "SMALLINT UNSIGNED")
  private Integer lineNumber;

  @Column(name = "work_type", nullable = false, length = 100)
  private String workType;

  @Column(name = "work_subtype", length = 100)
  private String workSubtype;

  @Column(name = "total_work", precision = 14, scale = 3, nullable = false)
  private BigDecimal totalWork;

  @Column(name = "amount", precision = 14, scale = 2, nullable = false)
  private BigDecimal amount;

  @Column(name = "created_at", nullable = false, insertable = false, updatable = false)
  private LocalDateTime createdAt;

  @Column(name = "updated_at", nullable = false, insertable = false, updatable = false)
  private LocalDateTime updatedAt;
}
