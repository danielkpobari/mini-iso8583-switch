package com.baghadom.mini_switch.domain;

import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.Id;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Entity
@Data
@AllArgsConstructor
@NoArgsConstructor
public class Transaction {

    @Id
    @GeneratedValue
    private Long id;

    private String pan;
    private String amount;
    private String stan;
    private String responseCode;
    private boolean reversed;

    public Transaction(String pan, String amount, String stan, String responseCode) {
        this.pan = pan;
        this.amount = amount;
        this.stan = stan;
        this.responseCode = responseCode;
        this.reversed = false;
    }
}
