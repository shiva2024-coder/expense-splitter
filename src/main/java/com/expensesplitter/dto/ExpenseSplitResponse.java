package com.expensesplitter.dto;

import java.math.BigDecimal;

public class ExpenseSplitResponse {

    private Long memberId;
    private String memberName;
    private BigDecimal shareAmount;

    public ExpenseSplitResponse() {
    }

    public ExpenseSplitResponse(Long memberId, String memberName, BigDecimal shareAmount) {
        this.memberId = memberId;
        this.memberName = memberName;
        this.shareAmount = shareAmount;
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

    public BigDecimal getShareAmount() {
        return shareAmount;
    }

    public void setShareAmount(BigDecimal shareAmount) {
        this.shareAmount = shareAmount;
    }
}
