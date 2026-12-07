package com.benchpress.coupon;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.benchpress.TestcontainersConfiguration;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.JdbcTemplate;

@Import(TestcontainersConfiguration.class)
@SpringBootTest(properties = {"benchpress.admin.username=admin", "benchpress.admin.password=test"})
class NaiveCouponIssuerTest {

    @Autowired
    NaiveCouponIssuer issuer;
    @Autowired
    CouponController controller;
    @Autowired
    JdbcTemplate jdbc;

    @BeforeEach
    void setUp() {
        jdbc.update("DELETE FROM coupon.coupon_issue");
        jdbc.update("DELETE FROM coupon.coupon_event");
        jdbc.update("INSERT INTO coupon.coupon_event (id, name, total_quantity, issued_quantity, created_at) VALUES (1, 'test', 2, 0, NOW())");
    }

    @Test
    void 재고만큼_발급하고_이후는_소진() {
        issuer.issue(1L, 10L);
        issuer.issue(1L, 11L);

        assertThatThrownBy(() -> issuer.issue(1L, 12L)).isInstanceOf(CouponException.SoldOut.class);
        assertThat(controller.stats(1L)).isEqualTo(new CouponController.CouponStats(1L, 2, 2, 2, 0));
    }

    @Test
    void 같은_회원은_한_번만_발급() {
        issuer.issue(1L, 10L);

        assertThatThrownBy(() -> issuer.issue(1L, 10L)).isInstanceOf(CouponException.AlreadyIssued.class);
    }
}
