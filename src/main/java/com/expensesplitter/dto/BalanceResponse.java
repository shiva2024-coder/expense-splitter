package com.expensesplitter.dto;

import java.math.BigDecimal;

public class BalanceResponse {

    private Long memberId;
    private String memberName;
    private BigDecimal netBalance;

    public BalanceResponse() {
    }

    public BalanceResponse(Long memberId, String memberName, BigDecimal netBalance) {
        this.memberId = memberId;
        this.memberName = memberName;
        this.netBalance = netBalance;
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

    public BigDecimal getNetBalance() {
        return netBalance;
    }

    public void setNetBalance(BigDecimal netBalance) {
        this.netBalance = netBalance;
    }
}
