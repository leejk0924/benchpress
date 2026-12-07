package com.benchpress.coupon;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.LocalDateTime;

@Entity
@Table(catalog = "coupon", name = "coupon_event")
public class CouponEvent {

    @Id
    private Long id;
    private String name;
    private int totalQuantity;
    private int issuedQuantity;
    private LocalDateTime createdAt;

    protected CouponEvent() {
    }

    public boolean isSoldOut() {
        return issuedQuantity >= totalQuantity;
    }

    public void increaseIssued() {
        issuedQuantity++;
    }

    public Long getId() { return id; }
    public int getTotalQuantity() { return totalQuantity; }
    public int getIssuedQuantity() { return issuedQuantity; }
}
