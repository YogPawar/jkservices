package com.jkservice.customer.repository;

import com.jkservice.customer.entity.CustomerEntity;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface CustomerRepository extends JpaRepository<CustomerEntity, Long> {

  Optional<CustomerEntity> findByIdAndBusinessId(Long customerId, Long businessId);

  List<CustomerEntity> findAllByBusinessIdAndIdIn(
          Long businessId, Collection<Long> customerIds);

  boolean existsByBusinessIdAndCustomerCode(Long businessId, String customerCode);
}
