package com.benchpress.coupon;

import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/**
 * v3-pessimistic: 이벤트 행을 배타 락으로 잡은 뒤 확인 → 저장.
 * 같은 이벤트의 발급 요청이 한 줄로 처리되므로 초과 발급과 중복 발급이 없다.
 * 대신 모든 요청이 이벤트 행 하나를 두고 줄을 서고, 락을 기다리는 동안 커넥션을 쥐고 있다.
 */
@Component
public class PessimisticCouponIssuer implements CouponIssuer {

    private final CouponEventRepository eventRepository;
    private final CouponIssueRepository issueRepository;

    public PessimisticCouponIssuer(CouponEventRepository eventRepository, CouponIssueRepository issueRepository) {
        this.eventRepository = eventRepository;
        this.issueRepository = issueRepository;
    }

    @Override
    public String variant() {
        return "v3-pessimistic";
    }

    @Override
    @Transactional
    public void issue(Long eventId, Long memberId) {
        CouponEvent event = eventRepository.findByIdForUpdate(eventId)
                .orElseThrow(() -> new CouponException.EventNotFound(eventId));
        // REPEATABLE READ 의 읽기 스냅샷은 첫 일반 SELECT 에서 만들어진다.
        // 이 조회는 락을 얻은 뒤라서 앞서 락을 쥐었던 트랜잭션의 발급 행까지 보인다.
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
