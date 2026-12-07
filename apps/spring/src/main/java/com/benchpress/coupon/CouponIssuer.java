package com.benchpress.coupon;

/**
 * 쿠폰 발급 전략. 개선 단계마다 구현체(variant)를 하나씩 추가하고, 이전 구현은 지우지 않는다.
 */
public interface CouponIssuer {

    /** URL 경로에 쓰이는 이름 (예: v1-naive) */
    String variant();

    void issue(Long eventId, Long memberId);
}
