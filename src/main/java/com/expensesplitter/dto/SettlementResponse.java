package com.expensesplitter.dto;

import com.expensesplitter.currency.CurrencySupport;

import java.math.BigDecimal;

public class SettlementResponse {

    private Long fromMemberId;
    private String fromMemberName;
    private Long toMemberId;
    private String toMemberName;
    private BigDecimal amount;
    private String currency;

    public SettlementResponse() {
    }

    public SettlementResponse(Long fromMemberId, String fromMemberName,
                              Long toMemberId, String toMemberName,
                              BigDecimal amount) {
        this(fromMemberId, fromMemberName, toMemberId, toMemberName, amount, CurrencySupport.DEFAULT_CURRENCY);
    }

    public SettlementResponse(Long fromMemberId, String fromMemberName,
                              Long toMemberId, String toMemberName,
                              BigDecimal amount, String currency) {
        this.fromMemberId = fromMemberId;
        this.fromMemberName = fromMemberName;
        this.toMemberId = toMemberId;
        this.toMemberName = toMemberName;
        this.amount = amount;
        this.currency = currency;
    }

    public Long getFromMemberId() {
        return fromMemberId;
    }

    public void setFromMemberId(Long fromMemberId) {
        this.fromMemberId = fromMemberId;
    }

    public String getFromMemberName() {
        return fromMemberName;
    }

    public void setFromMemberName(String fromMemberName) {
        this.fromMemberName = fromMemberName;
    }

    public Long getToMemberId() {
        return toMemberId;
    }

    public void setToMemberId(Long toMemberId) {
        this.toMemberId = toMemberId;
    }

    public String getToMemberName() {
        return toMemberName;
    }

    public void setToMemberName(String toMemberName) {
        this.toMemberName = toMemberName;
    }

    public BigDecimal getAmount() {
        return amount;
    }

    public void setAmount(BigDecimal amount) {
        this.amount = amount;
    }

    public String getCurrency() {
        return currency;
    }

    public void setCurrency(String currency) {
        this.currency = currency;
    }
}
