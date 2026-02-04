package com.codejargon.batch.model;


import jakarta.persistence.*;
import java.math.BigDecimal;

@Entity
@Table(name = "ACCOUNT")
public class AccountEntity {

    @Id
    @Column(name = "ACCOUNT_NO", nullable = false)
    private String accountNo;

    @Column(name = "ACCOUNT_TYPE", nullable = false)
    private String accountType;

    @Column(name = "BALANCE", precision = 15, scale = 2)
    private BigDecimal balance;

    /* ========= Getters & Setters ========= */

    public String getAccountNo() {
        return accountNo;
    }

    public void setAccountNo(String accountNo) {
        this.accountNo = accountNo;
    }

    public String getAccountType() {
        return accountType;
    }

    public void setAccountType(String accountType) {
        this.accountType = accountType;
    }

    public BigDecimal getBalance() {
        return balance;
    }

    public void setBalance(BigDecimal balance) {
        this.balance = balance;
    }
}

