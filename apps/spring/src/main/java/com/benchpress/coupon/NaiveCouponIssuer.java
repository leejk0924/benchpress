package com.benchpress.coupon;

import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/**
 * v1-naive: 조회 → 확인 → 저장.
 * 동시 요청이 같은 재고 값을 읽고 각자 저장하므로 초과 발급과 중복 발급이 발생한다 (의도된 문제).
 */
@Component
public class NaiveCouponIssuer implements CouponIssuer {

    private final CouponEventRepository eventRepository;
    private final CouponIssueRepository issueRepository;

    public NaiveCouponIssuer(CouponEventRepository eventRepository, CouponIssueRepository issueRepository) {
        this.eventRepository = eventRepository;
        this.issueRepository = issueRepository;
    }

    @Override
    public String variant() {
        return "v1-naive";
    }

    @Override
    @Transactional
    public void issue(Long eventId, Long memberId) {
        CouponEvent event = eventRepository.findById(eventId)
                .orElseThrow(() -> new CouponException.EventNotFound(eventId));
        if (issueRepository.existsByEventIdAndMemberId(eventId, memberId)) {
            throw new CouponException.AlreadyIssued();
        }
        if (event.isSoldOut()) {
            throw new CouponException.SoldOut();
        }
        event.increaseIssued();
        issueRepository.save(new CouponIssue(eventId, memberId));
    }
}
