package com.vmetrix.querymanager.metadata.loader;

import com.vmetrix.querymanager.domain.model.QmEntity;
import com.vmetrix.querymanager.domain.model.QmRelationship;
import com.vmetrix.querymanager.repository.QmEntityRepository;
import com.vmetrix.querymanager.repository.QmRelationshipRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Component
@RequiredArgsConstructor
public class MetadataLoader {

    private final QmEntityRepository entityRepository;
    private final QmRelationshipRepository relationshipRepository;

    @Transactional(readOnly = true)
    public List<QmEntity> loadAllEntities() {
        return entityRepository.findAllWithColumns();
    }

    @Transactional(readOnly = true)
    public List<QmRelationship> loadAllRelationships() {
        return relationshipRepository.findAll();
    }
}
