package com.jkservice.work.entity;

import jakarta.persistence.*;
import java.time.LocalDateTime;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
@Entity
@Table(
    name = "work_subtypes",
    uniqueConstraints = {
      @UniqueConstraint(
          name = "uk_work_subtype_name",
          columnNames = {"business_id", "work_type_id", "name"}),
      @UniqueConstraint(
          name = "uk_work_subtype_id_business_type",
          columnNames = {"id", "business_id", "work_type_id"})
    },
    indexes = {
      @Index(
          name = "idx_work_subtypes_type_active",
          columnList = "business_id, work_type_id, active")
    })
public class WorkSubtypeEntity {

  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  @Column(name = "id")
  private Long id;

  @Column(name = "business_id", nullable = false)
  private Long businessId;

  @Column(name = "work_type_id", nullable = false)
  private Long workTypeId;

  @Column(name = "name", length = 100, nullable = false)
  private String name;

  @Column(name = "active", nullable = false)
  private boolean active;

  @Column(name = "created_at", nullable = false, insertable = false, updatable = false)
  private LocalDateTime createdAt;

  @Column(name = "updated_at", nullable = false, insertable = false, updatable = false)
  private LocalDateTime updatedAt;
}
