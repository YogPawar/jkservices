package com.jkservice.work.repository;

import java.math.BigDecimal;

public interface WorkEntryItemAggregateProjection {

  Long getWorkEntryId();

  Long getItemCount();

  BigDecimal getTotalAmount();
}
