package com.baghadom.mini_switch.repository;

import com.baghadom.mini_switch.domain.Transaction;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface TransactionRepository extends JpaRepository<Transaction, Long> {
    Optional<Transaction> findByStan(String stan);
}
