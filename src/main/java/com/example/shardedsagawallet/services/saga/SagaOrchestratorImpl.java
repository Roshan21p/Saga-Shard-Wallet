package com.example.shardedsagawallet.services.saga;

import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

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
    @Transactional 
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
    @Transactional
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
                .findBySagaInstanceIdAndStepNameAndStatus(sagaInstanceId, stepName, StepStatus.PENDING)
                .orElse(SagaStep.builder()
                        .sagaInstanceId(sagaInstanceId)
                        .stepName(stepName)
                        .status(StepStatus.PENDING)
                        .build()); // Fetch the SagaStep from the database or create a new one if it doesn't exist

        if (sagaStepDB.getId() == null) {
            sagaStepDB = sagaStepRepository.save(sagaStepDB); // Save the new SagaStep to the database if it doesn't
                                                              // exist
        }

        try {
            SagaContext sagaContext = objectMapper.readValue(sagaInstance.getContext(), SagaContext.class); // Deserialize the SagaContext from JSON
            sagaStepDB.markAsRunning(); // Update the SagaStep status to RUNNING
            sagaStepRepository.save(sagaStepDB); // Save the updated SagaStep to the database

            boolean success = sagaStep.execute(sagaContext); // Execute the step logic

            if(success) {
                sagaStepDB.markAsCompleted(); // Update the SagaStep status to COMPLETED
                sagaStepRepository.save(sagaStepDB); // Save the updated SagaStep to the database

                sagaInstance.setCurrentStep(stepName); // Update the current step in the SagaInstance
                sagaInstance.markAsRunning(); // Update the SagaInstance status to RUNNING
                sagaInstanceRepository.save(sagaInstance); // Save the updated SagaInstance to the database
                
                log.info("Step '{}' executed successfully for saga instance ID: {}", stepName, sagaInstanceId);
                return true; // Return true indicating that the step execution was successful
            } else {
                sagaStepDB.markAsFailed(); // Update the SagaStep status to FAILED
                sagaStepRepository.save(sagaStepDB); // Save the updated SagaStep to the database

                log.error("Step '{}' execution failed for saga instance ID: {}", stepName, sagaInstanceId);
                return false; // Return false indicating that the step execution failed
            }

        } catch (Exception e) {
            log.error("Error executing step '{}' for saga instance ID: {}: {}", stepName, sagaInstanceId, e.getMessage(), e);
            sagaStepDB.markAsFailed();
            sagaStepDB.setErrorMessage(e.getMessage());
            sagaStepRepository.save(sagaStepDB); // Update the SagaStep status to FAILED in the database
            return false; // Return false indicating that the step execution failed
        }
    }

    @Override
    public boolean compensateStep(Long sagaInstanceId, String stepName) {
        log.info("Compensating step '{}' for saga instance ID: {}", stepName, sagaInstanceId);
        
        SagaInstance sagaInstance = sagaInstanceRepository.findById(sagaInstanceId)
                .orElseThrow(() -> new RuntimeException("Saga instance not found")); // Fetch the SagaInstance from the database

        SagaStepInterface step = sagaStepFactory.getSagaStep(stepName); // Retrieve the corresponding SagaStep based on the step name
        if(step == null) {
            log.error("Saga step '{}' not found for compensation in saga instance ID: {}", stepName, sagaInstanceId);
            throw new RuntimeException("Saga step not found for compensation");
        }

        SagaStep sagaStepDB = sagaStepRepository
                .findBySagaInstanceIdAndStepNameAndStatus(sagaInstanceId, stepName, StepStatus.COMPLETED)
                .orElse(null); // no such step found, it might have been compensated already or not executed yet

        if(sagaStepDB.getId() == null) {
            log.error("Step {} not found in the db for saga instance {}, so it is already compensated or not executed yet", stepName, sagaInstanceId);
            return true; // No completed step found to compensate
        }

        try {
            SagaContext sagaContext = objectMapper.readValue(sagaInstance.getContext(), SagaContext.class); // Deserialize the SagaContext from JSON
            sagaStepDB.markAsCompensating(); // Update the SagaStep status to COMPENSATING
            sagaStepRepository.save(sagaStepDB); // Save the updated SagaStep to the database

            boolean success = step.compensate(sagaContext); // Execute the compensation logic

            if(success) {
                sagaStepDB.markAsCompensated(); // Update the SagaStep status to COMPENSATED
                sagaStepRepository.save(sagaStepDB); // Save the updated SagaStep to the database

                log.info("Step '{}' compensated successfully for saga instance ID: {}", stepName, sagaInstanceId);
                return true; // Return true indicating that the compensation was successful
            } else {
                sagaStepDB.markAsFailed(); // Update the SagaStep status to FAILED
                sagaStepRepository.save(sagaStepDB); // Save the updated SagaStep to the database

                log.error("Compensation for step '{}' failed for saga instance ID: {}", stepName, sagaInstanceId);
                return false; // Return false indicating that the compensation failed
            }

        } catch (Exception e) {
            sagaStepDB.markAsFailed(); // Update the SagaStep status to FAILED
            sagaStepRepository.save(sagaStepDB); // Save the updated SagaStep to the database
            log.error("Error compensating step '{}' for saga instance ID: {}: {}", stepName);
            return false; // Return false indicating that the compensation failed due to an exception
        }


    }

    @Override
    @Transactional 
    public SagaInstance getSagaInstance(Long sagaInstanceId) {
        log.info("Fetching saga instance with ID: {}", sagaInstanceId);
        // Implementation for retrieving a SagaInstance by its ID from the database

        return sagaInstanceRepository.findById(sagaInstanceId)
                .orElseThrow(() -> new RuntimeException("Saga instance not found")); // Fetch the SagaInstance from the database
    }

    @Override
    @Transactional
    public void compensateSaga(Long sagaInstanceId) {
        log.info("Compensating entire saga for saga instance ID: {}", sagaInstanceId);
        SagaInstance sagaInstance = sagaInstanceRepository.findById(sagaInstanceId)
                .orElseThrow(() -> new RuntimeException("Saga instance not found")); // Fetch the SagaInstance from the database
        
        // Fetch all completed steps for the saga instance
        List<SagaStep> completedSteps = sagaStepRepository.findCompletedStepBySagaInstanceId(sagaInstanceId);

        boolean allCompensated = true;
        for (SagaStep step : completedSteps) {
            boolean compensated = compensateStep(sagaInstanceId, step.getStepName()); // Compensate each completed step
            if (!compensated) {
                allCompensated = false; // If any step fails to compensate, mark the overall compensation as failed
                log.error("Failed to compensate step '{}' for saga instance ID: {}", step.getStepName(), sagaInstanceId);
            }
        }
        if (allCompensated) {
            log.info("All steps compensated successfully for saga instance ID: {}", sagaInstanceId);
            sagaInstance.markAsCompensated(); // Update the SagaInstance status to COMPENSATED
            sagaInstanceRepository.save(sagaInstance); // Save the updated SagaInstance to the database

        } else {
            log.error("Some steps failed to compensate for saga instance ID: {}", sagaInstanceId);
            sagaInstance.markAsFailed(); // Update the SagaInstance status to FAILED
            sagaInstanceRepository.save(sagaInstance); // Save the updated SagaInstance to the database
        }
    }

    @Override
    @Transactional
    public void failSaga(Long sagaInstanceId, String errorMessage) {
        log.error("Failing saga for saga instance ID: {} with error message: {}", sagaInstanceId, errorMessage);
        SagaInstance sagaInstance = sagaInstanceRepository.findById(sagaInstanceId)
                .orElseThrow(() -> new RuntimeException("Saga instance not found")); // Fetch the SagaInstance from the database
                sagaInstance.markAsFailed(); // Update the SagaInstance status to FAILED
        sagaInstanceRepository.save(sagaInstance); // Save the updated SagaInstance to the database

        compensateSaga(sagaInstanceId); // Compensate the entire saga to roll back any completed steps

        log.info("Saga failed and compensated for saga instance ID: {}", sagaInstanceId);
    }


    @Override
    @Transactional
    public void completeSaga(Long sagaInstanceId) {
        log.info("Completing saga for saga instance ID: {}", sagaInstanceId);
        SagaInstance sagaInstance = sagaInstanceRepository.findById(sagaInstanceId)
                .orElseThrow(() -> new RuntimeException("Saga instance not found")); // Fetch the SagaInstance from the database
        sagaInstance.markAsCompleted(); // Update the SagaInstance status to COMPLETED
        sagaInstanceRepository.save(sagaInstance); // Save the updated SagaInstance to the database
    }

}
