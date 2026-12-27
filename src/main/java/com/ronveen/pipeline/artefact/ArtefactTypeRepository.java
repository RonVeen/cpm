package com.ronveen.pipeline.artefact;

import org.springframework.data.jdbc.repository.query.Query;
import org.springframework.data.repository.ListCrudRepository;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface ArtefactTypeRepository extends ListCrudRepository<ArtefactType, Long> {

    List<ArtefactType> findAllByOrderBySortOrderAscNameAsc();

    @Query("SELECT * FROM artefact_types WHERE active = TRUE ORDER BY sort_order ASC, name ASC")
    List<ArtefactType> findByActiveTrueOrderBySortOrderAscNameAsc();

    Optional<ArtefactType> findByCode(String code);

    boolean existsByCode(String code);

    List<ArtefactType> findByCodeInOrderBySortOrderAsc(Collection<String> codes);
}
