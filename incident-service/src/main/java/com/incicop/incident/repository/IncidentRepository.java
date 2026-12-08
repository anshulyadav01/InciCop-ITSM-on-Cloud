package com.incicop.incident.repository;

import com.incicop.incident.entity.Incident;
import com.incicop.incident.entity.IncidentStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;

public interface IncidentRepository extends JpaRepository<Incident, Long>, JpaSpecificationExecutor<Incident> {

    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query("""
            UPDATE Incident i
            SET i.assignedEngineerId = :engineerId,
                i.assignedEngineerName = :engineerName,
                i.status = :assignedStatus,
                i.updatedAt = :now,
                i.version = i.version + 1
            WHERE i.id = :id
              AND i.status = :openStatus
              AND i.assignedEngineerId IS NULL
            """)
    int claimUnassignedIncident(
            @Param("id") Long id,
            @Param("engineerId") Long engineerId,
            @Param("engineerName") String engineerName,
            @Param("openStatus") IncidentStatus openStatus,
            @Param("assignedStatus") IncidentStatus assignedStatus,
            @Param("now") Instant now
    );

    long countByCreatedByUserId(Long createdByUserId);

    long countByCreatedByUserIdAndStatus(Long createdByUserId, IncidentStatus status);

    long countByStatusAndAssignedEngineerIdIsNull(IncidentStatus status);

    long countByAssignedEngineerIdAndStatus(Long assignedEngineerId, IncidentStatus status);

    long countByStatus(IncidentStatus status);
}
