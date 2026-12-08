package com.incicop.incident.repository;

import com.incicop.incident.entity.IncidentActivity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface IncidentActivityRepository extends JpaRepository<IncidentActivity, Long> {

    List<IncidentActivity> findByIncidentIdOrderByCreatedAtAscIdAsc(Long incidentId);
}
