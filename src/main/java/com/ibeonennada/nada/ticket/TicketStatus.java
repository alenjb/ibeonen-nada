package com.ibeonennada.nada.ticket;

public enum TicketStatus {
    /** 생성만 됨 */
    GENERATED,
    /** 구매 요청 중 */
    PURCHASING,
    /** 구매 확인됨 */
    PURCHASED,
    /** 구매되지 않은 것이 확인됨 */
    FAILED,
    /** 결과 불명. 내역 확인 전까지 재구매 금지 */
    NEEDS_CHECK
}
