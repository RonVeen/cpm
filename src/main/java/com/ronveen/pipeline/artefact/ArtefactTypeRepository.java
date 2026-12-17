package com.ronveen.pipeline.artefact;

import org.springframework.data.repository.ListCrudRepository;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface ArtefactTypeRepository extends ListCrudRepository<ArtefactType, Long> {

    List<ArtefactType> findAllByOrderBySortOrderAscNameAsc();

    List<ArtefactType> findByActiveTrueOrderBySortOrderAscNameAsc();

    Optional<ArtefactType> findByCode(String code);

    List<ArtefactType> findByCodeInOrderBySortOrderAsc(Collection<String> codes);
}
