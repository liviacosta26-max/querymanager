package com.vmetrix.querymanager.repository;

import com.vmetrix.querymanager.domain.model.QmRelationship;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface QmRelationshipRepository extends JpaRepository<QmRelationship, Long> {

    List<QmRelationship> findBySourceEntity(String sourceEntity);
}
