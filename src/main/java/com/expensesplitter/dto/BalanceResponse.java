package com.expensesplitter.dto;

import com.expensesplitter.currency.CurrencySupport;

import java.math.BigDecimal;
import java.util.LinkedHashMap;
import java.util.Map;

public class BalanceResponse {

    private Long memberId;
    private String memberName;
    private String currency;
    private BigDecimal netBalance;
    private Map<String, BigDecimal> balancesByCurrency = new LinkedHashMap<>();

    public BalanceResponse() {
    }

    public BalanceResponse(Long memberId, String memberName, BigDecimal netBalance) {
        this(memberId, memberName, CurrencySupport.DEFAULT_CURRENCY, netBalance, Map.of());
    }

    public BalanceResponse(Long memberId,
                           String memberName,
                           String currency,
                           BigDecimal netBalance,
                           Map<String, BigDecimal> balancesByCurrency) {
        this.memberId = memberId;
        this.memberName = memberName;
        this.currency = currency;
        this.netBalance = netBalance;
        this.balancesByCurrency = balancesByCurrency;
    }

    public Long getMemberId() {
        return memberId;
    }

    public void setMemberId(Long memberId) {
        this.memberId = memberId;
    }

    public String getMemberName() {
        return memberName;
    }

    public void setMemberName(String memberName) {
        this.memberName = memberName;
    }

    public String getCurrency() {
        return currency;
    }

    public void setCurrency(String currency) {
        this.currency = currency;
    }

    public BigDecimal getNetBalance() {
        return netBalance;
    }

    public void setNetBalance(BigDecimal netBalance) {
        this.netBalance = netBalance;
    }

    public Map<String, BigDecimal> getBalancesByCurrency() {
        return balancesByCurrency;
    }

    public void setBalancesByCurrency(Map<String, BigDecimal> balancesByCurrency) {
        this.balancesByCurrency = balancesByCurrency;
    }
}
