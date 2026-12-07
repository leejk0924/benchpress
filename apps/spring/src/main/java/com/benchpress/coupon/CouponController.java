package com.benchpress.coupon;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

@RestController
public class CouponController {

    private final Map<String, CouponIssuer> issuers;
    private final CouponEventRepository eventRepository;
    private final CouponIssueRepository issueRepository;

    public CouponController(List<CouponIssuer> issuers,
                            CouponEventRepository eventRepository,
                            CouponIssueRepository issueRepository) {
        this.issuers = issuers.stream().collect(Collectors.toMap(CouponIssuer::variant, Function.identity()));
        this.eventRepository = eventRepository;
        this.issueRepository = issueRepository;
    }

    @PostMapping("/api/{variant}/coupon-events/{eventId}/issue")
    public ResponseEntity<Void> issue(@PathVariable String variant,
                                      @PathVariable Long eventId,
                                      @Valid @RequestBody IssueRequest request) {
        CouponIssuer issuer = issuers.get(variant);
        if (issuer == null) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "알 수 없는 variant: " + variant);
        }
        issuer.issue(eventId, request.memberId());
        return ResponseEntity.status(HttpStatus.CREATED).build();
    }

    /** 정합성 검사용: k6 teardown 에서 호출한다 */
    @GetMapping("/api/coupon-events/{eventId}/stats")
    public CouponStats stats(@PathVariable Long eventId) {
        CouponEvent event = eventRepository.findById(eventId)
                .orElseThrow(() -> new CouponException.EventNotFound(eventId));
        long issuedRows = issueRepository.countByEventId(eventId);
        long distinctMembers = issueRepository.countDistinctMemberByEventId(eventId);
        return new CouponStats(eventId, event.getTotalQuantity(), event.getIssuedQuantity(),
                issuedRows, issuedRows - distinctMembers);
    }

    @ExceptionHandler(CouponException.class)
    public ResponseEntity<Map<String, String>> handle(CouponException e) {
        HttpStatus status = e instanceof CouponException.EventNotFound ? HttpStatus.NOT_FOUND : HttpStatus.CONFLICT;
        return ResponseEntity.status(status).body(Map.of("code", e.getCode(), "message", e.getMessage()));
    }

    public record IssueRequest(@NotNull Long memberId) {
    }

    /**
     * @param issuedQuantity   coupon_event.issued_quantity 컬럼 값 (갱신 손실이 나면 실제 발급 수와 어긋난다)
     * @param issuedRows       실제 발급 행 수
     * @param duplicateIssues  같은 회원에게 중복 발급된 수
     */
    public record CouponStats(Long eventId, int totalQuantity, int issuedQuantity,
                              long issuedRows, long duplicateIssues) {
    }
}
