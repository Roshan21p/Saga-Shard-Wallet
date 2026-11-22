package com.example.shardedsagawallet.services.saga;

import org.springframework.stereotype.Service;

import com.example.shardedsagawallet.repositories.SagaInstanceRepository;
import com.example.shardedsagawallet.repositories.SagaStepRepository;
import com.example.shardedsagawallet.schema.SagaInstance;
import com.example.shardedsagawallet.schema.SagaStatus;
import com.example.shardedsagawallet.schema.SagaStep;
import com.example.shardedsagawallet.schema.StepStatus;
import com.example.shardedsagawallet.services.steps.SagaStepFactory;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import tools.jackson.databind.ObjectMapper;

@Service
@RequiredArgsConstructor
@Slf4j
public class SagaOrchestratorImpl implements SagaOrchestrator {

    private final ObjectMapper objectMapper; // ObjectMapper for JSON serialization and deserialization, injected via constructor

    private final SagaInstanceRepository sagaInstanceRepository; // Repository for accessing saga instance data, injected via constructor

    private final SagaStepRepository sagaStepRepository; // Repository for accessing saga step data, injected via constructor
    
    private final SagaStepFactory sagaStepFactory; // Factory for creating saga steps, injected via constructor

    @Override
    public Long startSaga(SagaContext context) {

        try {
            String contextJson = objectMapper.writeValueAsString(context); // Serialize the SagaContext to a JSON string
            SagaInstance sagaInstance = SagaInstance.builder()
                    .context(contextJson)
                    .status(SagaStatus.STARTED)
                    .build();

            sagaInstance = sagaInstanceRepository.save(sagaInstance); // Save the new SagaInstance to the database

            log.info("Saga started with ID: {}", sagaInstance.getId());

            return sagaInstance.getId(); // Return the ID of the newly created SagaInstance
        } catch (Exception e) {
            log.error("Error starting saga: {}", e.getMessage(), e);
            throw new RuntimeException("Failed to start saga", e); // Rethrow as a runtime exception for higher-level
                                                                   // handling
        }
    }

    @Override
    public boolean executeStep(Long sagaInstanceId, String stepName) {

        SagaInstance sagaInstance = sagaInstanceRepository.findById(sagaInstanceId)
                .orElseThrow(() -> new RuntimeException("Saga instance not found")); // Fetch the SagaInstance from the
                                                                                     // database

        SagaStepInterface sagaStep = sagaStepFactory.getSagaStep(stepName); // Retrieve the corresponding SagaStep based
                                                                            // on the step name

        if (sagaStep == null) {
            log.error("Saga step '{}' not found for saga instance ID: {}", stepName, sagaInstanceId);
            throw new RuntimeException("Saga step not found");
        }

        SagaStep sagaStepDB = sagaStepRepository
                .findBySagaInstanceIdAndStatus(sagaInstanceId, StepStatus.PENDING)
                .stream()
                .filter(step -> step.getStepName().equals(stepName))
                .findFirst()
                .orElse(SagaStep.builder()
                        .sagaInstanceId(sagaInstanceId)
                        .stepName(stepName)
                        .status(StepStatus.PENDING)
                        .build());

        if (sagaStepDB.getId() == null) {
            sagaStepDB = sagaStepRepository.save(sagaStepDB); // Save the new SagaStep to the database if it doesn't
                                                              // exist
        }

        try {
            SagaContext sagaContext = objectMapper.readValue(sagaInstance.getContext(), SagaContext.class); // Deserialize the SagaContext from JSON
            sagaStepDB.setStatus(StepStatus.RUNNING); // Update the SagaStep status to RUNNING
            sagaStepRepository.save(sagaStepDB); // Save the updated SagaStep to the database

            boolean success = sagaStep.execute(sagaContext); // Execute the step logic

            if(success) {
                sagaStepDB.setStatus(StepStatus.COMPLETED); // Update the SagaStep status to COMPLETED
                sagaStepRepository.save(sagaStepDB); // Save the updated SagaStep to the database

                sagaInstance.setCurrentStep(stepName); // Update the current step in the SagaInstance
                sagaInstance.setStatus(SagaStatus.RUNNING); // Update the SagaInstance status to RUNNING
                sagaInstanceRepository.save(sagaInstance); // Save the updated SagaInstance to the database
                
                log.info("Step '{}' executed successfully for saga instance ID: {}", stepName, sagaInstanceId);
                return true; // Return true indicating that the step execution was successful
            } else {
                sagaStepDB.setStatus(StepStatus.FAILED); // Update the SagaStep status to FAILED
                sagaStepRepository.save(sagaStepDB); // Save the updated SagaStep to the database

                log.error("Step '{}' execution failed for saga instance ID: {}", stepName, sagaInstanceId);
                return false; // Return false indicating that the step execution failed
            }

        } catch (Exception e) {
            log.error("Error executing step '{}' for saga instance ID: {}: {}", stepName, sagaInstanceId, e.getMessage(), e);
            sagaStepDB.setStatus(StepStatus.FAILED);
            sagaStepDB.setErrorMessage(e.getMessage());
            sagaStepRepository.save(sagaStepDB); // Update the SagaStep status to FAILED in the database
            return false; // Return false indicating that the step execution failed
        }
    }

    @Override
    public boolean compensateStep(Long sagaInstanceId, String stepName) {
        log.info("Compensating step '{}' for saga instance ID: {}", stepName, sagaInstanceId);
        // Implementation for compensating a specific step in the saga, including
        // fetching the SagaInstance and SagaStep,
        // executing the compensation logic, and updating the SagaInstance state
        // accordingly
        return false; // Placeholder return value, should return true if compensation was successful,
                      // false otherwise
    }

    @Override
    public SagaInstance getSagaInstance(Long sagaInstanceId) {
        log.info("Fetching saga instance with ID: {}", sagaInstanceId);
        // Implementation for retrieving a SagaInstance by its ID from the database
        return null; // Placeholder return value, should return the fetched SagaInstance
    }

    @Override
    public void compensateSaga(Long sagaInstanceId) {
        log.info("Compensating entire saga for saga instance ID: {}", sagaInstanceId);
        // Implementation for compensating the entire saga, including fetching the
        // SagaInstance,
        // executing compensation for all completed steps in reverse order, and updating
        // the SagaInstance state accordingly
    }

    @Override
    public void failSaga(Long sagaInstanceId, String errorMessage) {
        log.error("Failing saga for saga instance ID: {} with error message: {}", sagaInstanceId, errorMessage);
        // Implementation for marking the saga as failed, including updating the
        // SagaInstance state and logging the error message
    }

    @Override
    public void completeSaga(Long sagaInstanceId) {
        log.info("Completing saga for saga instance ID: {}", sagaInstanceId);
        // Implementation for marking the saga as completed, including updating the
        // SagaInstance state and logging the completion
    }

}
