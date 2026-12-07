package com.benchpress.coupon;

public sealed class CouponException extends RuntimeException {

    private final String code;

    private CouponException(String code, String message) {
        super(message);
        this.code = code;
    }

    public String getCode() {
        return code;
    }

    public static final class EventNotFound extends CouponException {
        public EventNotFound(Long eventId) {
            super("EVENT_NOT_FOUND", "쿠폰 이벤트가 없습니다: " + eventId);
        }
    }

    public static final class AlreadyIssued extends CouponException {
        public AlreadyIssued() {
            super("ALREADY_ISSUED", "이미 발급받은 쿠폰입니다");
        }
    }

    public static final class SoldOut extends CouponException {
        public SoldOut() {
            super("SOLD_OUT", "쿠폰이 모두 소진되었습니다");
        }
    }
}
