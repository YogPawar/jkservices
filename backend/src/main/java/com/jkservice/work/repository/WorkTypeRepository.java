package com.jkservice.work.repository;

import com.jkservice.work.entity.WorkTypeEntity;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface WorkTypeRepository extends JpaRepository<WorkTypeEntity, Long> {

  List<WorkTypeEntity> findAllByBusinessIdAndActiveTrueOrderByNameAsc(Long businessId);

  Optional<WorkTypeEntity> findByIdAndBusinessId(Long id, Long businessId);

  boolean existsByBusinessIdAndNameIgnoreCase(Long businessId, String name);

  boolean existsByBusinessIdAndNameIgnoreCaseAndIdNot(Long businessId, String name, Long id);
}
