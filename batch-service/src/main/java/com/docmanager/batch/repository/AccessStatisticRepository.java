package com.docmanager.batch.repository;

import com.docmanager.batch.entity.AccessStatistic;
import com.docmanager.batch.entity.AccessStatisticId;
import org.springframework.data.jpa.repository.JpaRepository;

public interface AccessStatisticRepository extends JpaRepository<AccessStatistic, AccessStatisticId> {}
