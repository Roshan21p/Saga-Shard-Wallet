package com.example.shardedsagawallet.services;

import java.math.BigDecimal;
import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.TransactionStatus;
import org.springframework.transaction.annotation.Transactional;

import com.example.shardedsagawallet.repositories.TransactionRepository;
import com.example.shardedsagawallet.schema.Transaction;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Service 
@RequiredArgsConstructor 
@Slf4j 
public class TransactionService {
    
    private final TransactionRepository transactionRepository; // Repository for managing transaction entities

    @Transactional 
    public Transaction createTransaction(Long fromWalletId, Long toWalletId, BigDecimal amount, String description) {
       
        log.info("Creating transaction from wallet {} to wallet {} with amount {} and description {}", fromWalletId, toWalletId, amount, description); // Logs the creation of a new transaction

        Transaction transaction = Transaction.builder()
                .fromWalletId(fromWalletId)
                .toWalletId(toWalletId)
                .amount(amount)
                .description(description)
                .build(); // Constructs a new Transaction object with the provided details

        Transaction savedTransaction = transactionRepository.save(transaction); // Saves the transaction to the database
        log.info("Transaction created with ID: {}", savedTransaction.getId()); // Logs the ID
        return savedTransaction; // Returns the saved transaction
    }

    public Transaction getTransactionById(Long transactionId) {
        log.info("Fetching transaction with ID: {}", transactionId); // Logs the retrieval of a transaction by ID
        return transactionRepository.findById(transactionId)
                .orElseThrow(() -> new RuntimeException("Transaction not found with ID: " + transactionId)); // Retrieves the transaction or throws an exception if not found
    }

    public List<Transaction> getTransactionByWalletId(Long walletId) {
        log.info("Fetching all transactions for wallet ID: {}", walletId); // Logs the retrieval of all transactions for a specific wallet
        return transactionRepository.findByWalletId(walletId); // Retrieves all transactions where the wallet is either the source or destination
    }

    public List<Transaction> getTransactionByFromWalletId(Long fromWalletId) {
        log.info("Fetching all transactions from wallet ID: {}", fromWalletId); // Logs the retrieval of all transactions from a specific wallet
        return transactionRepository.findByFromWalletId(fromWalletId); // Retrieves all transactions where the specified wallet is the source
    }

    public List<Transaction> getTransactionByToWalletId(Long toWalletId) {
        log.info("Fetching all transactions to wallet ID: {}", toWalletId); // Logs the retrieval of all transactions to a specific wallet
        return transactionRepository.findByToWalletId(toWalletId); // Retrieves all transactions where the specified wallet is the destination
    }

    public List<Transaction> getTransactionBySagaInstanceId(Long sagaInstanceId) {
        log.info("Fetching all transactions for saga instance ID: {}", sagaInstanceId); // Logs the retrieval of all transactions for a specific saga instance
        return transactionRepository.findBySagaInstanceId(sagaInstanceId); // Retrieves all transactions associated with the specified saga instance
    }

    public List<Transaction> getTransactionByStatus(TransactionStatus status) {
        log.info("Fetching all transactions with status: {}", status); // Logs the retrieval of all transactions with a specific status
        return transactionRepository.findByTransactionStatus(status); // Retrieves all transactions with the specified status
    }

    public void updateTransactionWithSagaInstanceId(Long transactionId, Long sagaInstanceId) {
        log.info("Updating transaction ID: {} with saga instance ID: {}", transactionId, sagaInstanceId); // Logs the update of a transaction with a saga instance ID
        Transaction transaction = getTransactionById(transactionId); // Retrieves the transaction by ID
        transaction.setSagaInstanceId(sagaInstanceId); // Sets the saga instance ID for the transaction
        transactionRepository.save(transaction); // Saves the updated transaction to the database
        log.info("Transaction ID: {} updated with saga instance ID: {}", transactionId, sagaInstanceId); // Logs the successful update
    }

}
