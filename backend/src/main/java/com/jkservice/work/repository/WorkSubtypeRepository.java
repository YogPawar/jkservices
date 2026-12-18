package com.jkservice.work.repository;

import com.jkservice.work.entity.WorkSubtypeEntity;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface WorkSubtypeRepository extends JpaRepository<WorkSubtypeEntity, Long> {

  List<WorkSubtypeEntity> findAllByBusinessIdAndWorkTypeIdAndActiveTrueOrderByNameAsc(
      Long businessId, Long workTypeId);

  Optional<WorkSubtypeEntity> findByIdAndBusinessIdAndWorkTypeId(
      Long id, Long businessId, Long workTypeId);

  boolean existsByBusinessIdAndWorkTypeIdAndNameIgnoreCase(
      Long businessId, Long workTypeId, String name);

  boolean existsByBusinessIdAndWorkTypeIdAndNameIgnoreCaseAndIdNot(
      Long businessId, Long workTypeId, String name, Long id);
}
