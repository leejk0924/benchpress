package com.benchpress.coupon;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.benchpress.TestcontainersConfiguration;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.function.IntFunction;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.JdbcTemplate;

@Import(TestcontainersConfiguration.class)
@SpringBootTest(properties = {"benchpress.admin.username=admin", "benchpress.admin.password=test"})
class PessimisticCouponIssuerTest {

    static final int STOCK = 10;
    static final int REQUESTS = 100;
    static final int THREADS = 32;

    @Autowired
    PessimisticCouponIssuer issuer;
    @Autowired
    CouponController controller;
    @Autowired
    JdbcTemplate jdbc;

    @BeforeEach
    void setUp() {
        jdbc.update("DELETE FROM coupon.coupon_issue");
        jdbc.update("DELETE FROM coupon.coupon_event");
        jdbc.update("INSERT INTO coupon.coupon_event (id, name, total_quantity, issued_quantity, created_at) VALUES (1, 'test', ?, 0, NOW())", STOCK);
    }

    @Test
    void 여러_회원이_동시에_요청해도_재고만큼만_발급() throws Exception {
        List<Outcome> outcomes = issueConcurrently(i -> 1000L + i);

        assertThat(outcomes).filteredOn(o -> o == Outcome.ISSUED).hasSize(STOCK);
        assertThat(outcomes).filteredOn(o -> o == Outcome.SOLD_OUT).hasSize(REQUESTS - STOCK);
        assertThat(controller.stats(1L)).isEqualTo(new CouponController.CouponStats(1L, STOCK, STOCK, STOCK, 0));
    }

    @Test
    void 같은_회원이_동시에_요청해도_한_번만_발급() throws Exception {
        List<Outcome> outcomes = issueConcurrently(i -> 1000L);

        assertThat(outcomes).filteredOn(o -> o == Outcome.ISSUED).hasSize(1);
        assertThat(outcomes).filteredOn(o -> o == Outcome.ALREADY_ISSUED).hasSize(REQUESTS - 1);
        assertThat(controller.stats(1L)).isEqualTo(new CouponController.CouponStats(1L, STOCK, 1, 1, 0));
    }

    @Test
    void 없는_이벤트에_요청하면_EventNotFound() {
        assertThatThrownBy(() -> issuer.issue(999L, 1L)).isInstanceOf(CouponException.EventNotFound.class);
    }

    enum Outcome { ISSUED, SOLD_OUT, ALREADY_ISSUED }

    private List<Outcome> issueConcurrently(IntFunction<Long> memberOf) throws Exception {
        CountDownLatch start = new CountDownLatch(1);
        try (ExecutorService pool = Executors.newFixedThreadPool(THREADS)) {
            List<Future<Outcome>> futures = new ArrayList<>();
            for (int i = 0; i < REQUESTS; i++) {
                Long memberId = memberOf.apply(i);
                futures.add(pool.submit(() -> {
                    start.await();
                    try {
                        issuer.issue(1L, memberId);
                        return Outcome.ISSUED;
                    } catch (CouponException.SoldOut e) {
                        return Outcome.SOLD_OUT;
                    } catch (CouponException.AlreadyIssued e) {
                        return Outcome.ALREADY_ISSUED;
                    }
                }));
            }
            start.countDown();
            List<Outcome> outcomes = new ArrayList<>();
            for (Future<Outcome> f : futures) {
                outcomes.add(f.get());
            }
            return outcomes;
        }
    }
}
