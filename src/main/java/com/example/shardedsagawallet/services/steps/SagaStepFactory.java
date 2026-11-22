package com.example.shardedsagawallet.services.steps;

import java.util.Map;

import org.springframework.stereotype.Component;

import com.example.shardedsagawallet.services.saga.SagaStepInterface;

import lombok.RequiredArgsConstructor;

@Component 
@RequiredArgsConstructor 
public class SagaStepFactory {
    
    private final Map<String, SagaStepInterface> sagaStepMap; // A map to hold all the saga steps, injected via constructor

    public static enum SagaStepType {
        DEBIT_SOURCE_WALLET_STEP,
        CREDIT_DESTINATION_WALLET_STEP,
        UPDATE_TRANSACTION_STATUS_STEP
    }


    public SagaStepInterface getSagaStep(String stepName) {
        return sagaStepMap.get(stepName); // Retrieves the saga step based on the provided step name
    }
}
