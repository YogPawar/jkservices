
package com.jkservice.work.repository;

import com.jkservice.work.entity.WorkEntryEntity;
import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface WorkEntryRepository extends JpaRepository<WorkEntryEntity, Long> {

    Page<WorkEntryEntity> findAllByBusinessIdAndFarmerIdOrderByWorkDateDescIdDesc(
            Long businessId, Long farmerId, Pageable pageable);

    Optional<WorkEntryEntity> findByIdAndBusinessIdAndFarmerId(
            Long id, Long businessId, Long farmerId);

    Optional<WorkEntryEntity> findByIdAndBusinessId(Long id, Long businessId);
}
