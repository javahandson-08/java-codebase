package com.javahandson.saga.orchestrator.saga;

import org.springframework.data.jpa.repository.JpaRepository;

public interface SagaRepository extends JpaRepository<SagaInstance, Long> {
}
