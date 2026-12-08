# `IncidentRepository.java`

- **Source Path**: [IncidentRepository.java](file:///e:/InciCop/incident-service/src/main/java/com/incicop/incident/repository/IncidentRepository.java)
- **Purpose**: Spring Data JPA repository for `incidents`, dynamic filtering, stats aggregations, and concurrency-safe ticket claiming.

## Critical Query: `claimUnassignedIncident`
Executes an atomic conditional `UPDATE` inside InnoDB:
- Matches `WHERE i.id = :id AND i.status = :openStatus AND i.assignedEngineerId IS NULL`.
- Atomically sets `assignedEngineerId`, `assignedEngineerName`, `status = ASSIGNED`, `updatedAt`, and increments `version`.
- Returns `1` on success or `0` if already claimed/missing, preventing double assignment under concurrent engineer requests.

## Safe Modifications
- Keep the `WHERE i.status = :openStatus AND i.assignedEngineerId IS NULL` predicate intact to preserve concurrency guarantees.
