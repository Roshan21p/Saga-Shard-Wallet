package com.example.config;

import java.util.HashMap;
import java.util.Map;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import com.example.shardedsagawallet.services.saga.SagaStepInterface;
import com.example.shardedsagawallet.services.steps.CreditDestinationWalletStep;
import com.example.shardedsagawallet.services.steps.DebitSourceWalletStep;
import com.example.shardedsagawallet.services.steps.UpdateTransactionStatus;
import com.example.shardedsagawallet.services.steps.SagaStepFactory.SagaStepType;

@Configuration 
public class SagaConfiguration {
    
    @Bean 
    public Map<String, SagaStepInterface> sagaSteps(DebitSourceWalletStep debitSourceWalletStep, CreditDestinationWalletStep creditDestinationWalletStep, UpdateTransactionStatus updateTransactionStatus) {
        
        Map<String, SagaStepInterface> sagaSteps = new HashMap<>(); // Creates a new HashMap to hold the saga steps

        sagaSteps.put(SagaStepType.DEBIT_SOURCE_WALLET_STEP.toString(), debitSourceWalletStep); // Maps the debit source wallet step to its corresponding key
        sagaSteps.put(SagaStepType.CREDIT_DESTINATION_WALLET_STEP.toString(), creditDestinationWalletStep); // Maps the credit destination wallet step to its corresponding key
        sagaSteps.put(SagaStepType.UPDATE_TRANSACTION_STATUS_STEP.toString(), updateTransactionStatus); // Maps the update transaction status step to its corresponding key
        return sagaSteps; // Returns a map of all beans implementing the SagaStepInterface, useful for orchestrating saga steps
    }
}
