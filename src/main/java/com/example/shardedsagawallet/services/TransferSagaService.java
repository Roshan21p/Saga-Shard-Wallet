package com.example.shardedsagawallet.services;

import java.math.BigDecimal;
import java.util.Map;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.example.shardedsagawallet.schema.Transaction;
import com.example.shardedsagawallet.services.saga.SagaContext;
import com.example.shardedsagawallet.services.saga.SagaOrchestrator;
import com.example.shardedsagawallet.services.steps.SagaStepFactory;
import com.example.shardedsagawallet.services.steps.SagaStepFactory.SagaStepType;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Service 
@RequiredArgsConstructor 
@Slf4j 
public class TransferSagaService {
    
    private final TransactionService transactionService; // Service for managing transactions
    private final SagaOrchestrator sagaOrchestrator; // Orchestrator for managing the saga pattern


    @Transactional 
    public Long initiateTransfer(Long fromWalletId, Long toWalletId, BigDecimal amount, String description) {
        log.info("Initiating transfer from wallet {} to wallet {} with amount {} and description {}", fromWalletId, toWalletId, amount, description); // Logs the initiation of a transfer

        Transaction transaction = transactionService.createTransaction(fromWalletId, toWalletId, amount, description); // Creates a new transaction

        SagaContext sagaCOntext = SagaContext.builder()
                .data(Map.ofEntries(
                    Map.entry("transactionId", transaction.getId()),
                    Map.entry("fromWalletId", fromWalletId),
                    Map.entry("toWalletId", toWalletId),
                    Map.entry("amount", amount),
                    Map.entry("description", description)
                ))
                .build(); // Builds a new SagaContext with relevant data for the transfer

        Long sagaInstanceId = sagaOrchestrator.startSaga(sagaCOntext); // Starts the saga process with the provided context
        log.info("Transfer saga initiated with instance ID: {}", sagaInstanceId); // Logs the instance ID of the initiated saga

        transactionService.updateTransactionWithSagaInstanceId(transaction.getId(), sagaInstanceId); // Updates the transaction with the saga instance ID

        executeTrasferSaga(sagaInstanceId); // Executes the transfer saga process
        return sagaInstanceId; // Returns the ID of the initiated saga instance
    }

    private void executeTrasferSaga(Long sagaInstanceId) {
        log.info("Executing transfer saga with instance ID: {}", sagaInstanceId); // Logs the execution of the transfer saga

        try {

            for(SagaStepType step : SagaStepFactory.TransferSagaSteps) {

                boolean stepResult = sagaOrchestrator.executeStep(sagaInstanceId, step.name()); // Executes each step of the saga in sequence
                if(!stepResult) {
                    log.error("Step {} failed for saga instance ID: {}", step.name(), sagaInstanceId); // Logs any step failure
                    sagaOrchestrator.failSaga(sagaInstanceId, "Step " + step.name() + " failed"); // Initiates compensation for the saga in case of failure
                    return; // Exits the method if a step fails
                }
            }

            sagaOrchestrator.completeSaga(sagaInstanceId); // Marks the saga as completed if all steps succeed
            log.info("Transfer saga completed successfully for instance ID: {}", sagaInstanceId); // Logs
        } catch (Exception e) {
            log.error("Error occurred during transfer saga execution for instance ID: {}. Error: {}", sagaInstanceId, e.getMessage()); // Logs any errors that occur during the saga execution
            sagaOrchestrator.failSaga(sagaInstanceId, "Error occurred during transfer saga execution"); // Initiates compensation for the saga in case of failure
        }
    }
}
