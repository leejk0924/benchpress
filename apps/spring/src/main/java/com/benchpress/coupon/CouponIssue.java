package com.benchpress.coupon;

import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.LocalDateTime;

@Entity
@Table(catalog = "coupon", name = "coupon_issue")
public class CouponIssue {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    private Long eventId;
    private Long memberId;
    private LocalDateTime issuedAt;

    protected CouponIssue() {
    }

    public CouponIssue(Long eventId, Long memberId) {
        this.eventId = eventId;
        this.memberId = memberId;
        this.issuedAt = LocalDateTime.now();
    }
}
