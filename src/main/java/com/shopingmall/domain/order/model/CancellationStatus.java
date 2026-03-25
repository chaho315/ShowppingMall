package com.shopingmall.domain.order.model;

/**
 * 주문 취소 상태
 */
public enum CancellationStatus {
    /** 취소 요청됨 */
    REQUESTED,
    
    /** 취소 승인됨 (환불 대기) */
    APPROVED,
    
    /** 환불 완료 */
    REFUNDED,
    
    /** 취소 거부됨 */
    REJECTED
}
