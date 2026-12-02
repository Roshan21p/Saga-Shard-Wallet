package com.example.shardedsagawallet.services;

import java.math.BigDecimal;
import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.example.shardedsagawallet.repositories.WalletRepository;
import com.example.shardedsagawallet.schema.Wallet;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Service 
@RequiredArgsConstructor 
@Slf4j 
public class WalletService {
    
    private final WalletRepository walletRepository; // Repository for managing wallet entities

    public Wallet createWallet(Long userId) {
        log.info("Creating wallet for user ID: {}", userId); // Logs the creation of a new wallet

        Wallet wallet = Wallet.builder()
                .userId(userId)
                .isActive(true) // Sets the wallet as active upon creation
                .balance(BigDecimal.ZERO) // Initializes the wallet balance to 0
                .build(); // Constructs a new Wallet object with the provided user ID and initial balance

        Wallet savedWallet = walletRepository.save(wallet); // Saves the wallet to the database
        log.info("Wallet created with ID: {}", savedWallet.getId()); // Logs the ID of the newly created wallet
        return savedWallet; // Returns the saved wallet
    }

    public Wallet getWalletById(Long Id) {
        log.info("Fetching wallet with ID: {}", Id); // Logs the retrieval of a wallet by ID
        return walletRepository.findById(Id)
                .orElseThrow(() -> new RuntimeException("Wallet not found with ID: " + Id)); // Retrieves the wallet or throws an exception if not found
    }

    public List<Wallet> getWalletsByUserId(Long userId) {
        log.info("Fetching all wallets for user ID: {}", userId); // Logs the retrieval of all wallets for a specific user
        return walletRepository.findByUserId(userId); // Retrieves all wallets associated with the specified user ID
    }

    @Transactional 
    public void debit(Long walletId, BigDecimal amount) {
        log.info("Debiting amount {} from wallet ID: {}", amount, walletId); // Logs the debit operation
        Wallet wallet = getWalletById(walletId); // Retrieves the wallet by ID
        wallet.debit(amount); // Debits the specified amount from the wallet's balance
        walletRepository.save(wallet); // Saves the updated wallet to the database
        log.info("Debited amount {} from wallet ID: {}. New balance: {}", amount, walletId, wallet.getBalance()); // Logs the new balance after debit
    }

    @Transactional 
    public void credit(Long walletId, BigDecimal amount) {
        log.info("Crediting amount {} to wallet ID: {}", amount, walletId); // Logs the credit operation
        Wallet wallet = getWalletById(walletId); // Retrieves the wallet by ID
        wallet.credit(amount); // Credits the specified amount to the wallet's balance
        walletRepository.save(wallet); // Saves the updated wallet to the database
        log.info("Credited amount {} to wallet ID: {}. New balance: {}", amount, walletId, wallet.getBalance()); // Logs the new balance after credit
    }

    public BigDecimal getWalletBalance(Long walletId) {
        log.info("Fetching balance for wallet ID: {}", walletId); // Logs the retrieval of the wallet balance
        Wallet wallet = getWalletById(walletId); // Retrieves the wallet by ID
        return wallet.getBalance(); // Returns the current balance of the wallet
    }
}
