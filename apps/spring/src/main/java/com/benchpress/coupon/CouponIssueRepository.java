package com.benchpress.coupon;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

public interface CouponIssueRepository extends JpaRepository<CouponIssue, Long> {

    boolean existsByEventIdAndMemberId(Long eventId, Long memberId);

    long countByEventId(Long eventId);

    @Query("select count(distinct i.memberId) from CouponIssue i where i.eventId = :eventId")
    long countDistinctMemberByEventId(Long eventId);
}
