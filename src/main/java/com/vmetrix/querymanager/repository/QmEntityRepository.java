package com.vmetrix.querymanager.repository;

import com.vmetrix.querymanager.domain.model.QmEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface QmEntityRepository extends JpaRepository<QmEntity, Long> {

    @Query("SELECT e FROM QmEntity e LEFT JOIN FETCH e.columns")
    List<QmEntity> findAllWithColumns();
}
