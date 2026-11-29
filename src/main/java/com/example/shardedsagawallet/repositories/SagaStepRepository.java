package com.example.shardedsagawallet.repositories;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.example.shardedsagawallet.schema.SagaStep;
import com.example.shardedsagawallet.schema.StepStatus;

public interface SagaStepRepository extends JpaRepository<SagaStep, Long> {
    
    List<SagaStep> findBySagaInstanceId(Long sagaInstanceId);

    List<SagaStep> findBySagaInstanceIdAndStatus(Long sagaInstanceId, StepStatus status);

    Optional<SagaStep> findBySagaInstanceIdAndStepNameAndStatus(Long sagaInstanceId, String stepName, StepStatus status);

    @Query ("SELECT s FROM SagaStep s WHERE s.sagaInstanceId = :sagaInstanceId AND s.status = com.example.shardedsagawallet.schema.StepStatus.COMPLETED")
    List<SagaStep> findCompletedStepBySagaInstanceId( @Param ("sagaInstanceId") Long sagaInstanceId);

    @Query("SELECT s FROM SagaStep s WHERE s.sagaInstanceId = :sagaInstanceId AND s.status IN (com.example.shardedsagawallet.schema.StepStatus.COMPLETED, com.example.shardedsagawallet.schema.StepStatus.COMPENSATED)")
    List<SagaStep> findCompletedOrCompensatedStepBySagaInstanceId( @Param ("sagaInstanceId") Long sagaInstanceId);
}
