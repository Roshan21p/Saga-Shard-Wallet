package com.example.shardedsagawallet.services.saga;

import com.example.shardedsagawallet.schema.SagaInstance;

public interface SagaOrchestrator {
    
    Long startSaga(SagaContext context); // Starts a new saga with the provided SagaContext, returning the sagaInstanceId for tracking

    boolean executeStep(Long sagaInstanceId, String stepName); // Executes the specified step in the saga, returning true if successful, false otherwise

    boolean compensateStep(Long sagaInstanceId, String stepName); // Compensates for the specified step in the saga, returning true if successful, false otherwise

    SagaInstance getSagaInstance(Long sagaInstanceId); // Retrieves the SagaInstance entity for the given sagaInstanceId, useful for tracking the state and progress of the saga

    void compensateSaga(Long sagaInstanceId); // Compensates the entire saga by executing compensation for all completed steps in reverse order, useful for rolling back changes in case of failures

    void failSaga(Long sagaInstanceId, String errorMessage); // Marks the saga as failed and logs the error message, useful for tracking failures and debugging

    void completeSaga(Long sagaInstanceId); // Marks the saga as completed, useful for tracking successful completion of the saga
}
