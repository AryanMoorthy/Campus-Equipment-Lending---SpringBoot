package edu.sst.campusequipmentlending.repository;

import edu.sst.campusequipmentlending.entity.LendingDeskProfile;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;

public interface LendingDeskProfileRepository extends JpaRepository<LendingDeskProfile, Long> {

    Optional<LendingDeskProfile> findByEmailIgnoreCase(String email);

    @Query(
            value = "SELECT DISTINCT p FROM LendingDeskProfile p JOIN p.supportedCategories c WHERE LOWER(c) = LOWER(:tag)",
            countQuery = "SELECT COUNT(DISTINCT p) FROM LendingDeskProfile p JOIN p.supportedCategories c WHERE LOWER(c) = LOWER(:tag)"
    )
    Page<LendingDeskProfile> findDistinctByTag(@Param("tag") String tag, Pageable pageable);
}
