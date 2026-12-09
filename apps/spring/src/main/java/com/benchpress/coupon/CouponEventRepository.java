package com.benchpress.coupon;

import jakarta.persistence.LockModeType;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;

public interface CouponEventRepository extends JpaRepository<CouponEvent, Long> {

    /** SELECT … FOR UPDATE: 트랜잭션이 끝날 때까지 이벤트 행에 배타 락을 건다 */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select e from CouponEvent e where e.id = :id")
    Optional<CouponEvent> findByIdForUpdate(Long id);
}
