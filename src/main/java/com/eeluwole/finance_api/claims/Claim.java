package com.eeluwole.finance_api.claims;

import com.eeluwole.finance_api.client.Client;
import com.eeluwole.finance_api.policy.Policy;
import jakarta.persistence.*;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;
import lombok.AllArgsConstructor;
import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Entity
@Table(name = "claims")
public class Claim {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @EqualsAndHashCode.Exclude
    private Long id;

    @ManyToOne(optional = false)
    @JoinColumn(name = "client_id", nullable = false)
    private Client client;

    @ManyToOne(optional = false)
    @JoinColumn(name = "policy_id", nullable = false)
    private Policy policy;

    @Enumerated(EnumType.STRING)
    private ClaimType type;

    @Column(precision = 19, scale = 2)
    private BigDecimal amount;

    private String description;

    @Enumerated(EnumType.STRING)
    private ClaimStatus status = ClaimStatus.SUBMITTED;

    private LocalDateTime createdAt = LocalDateTime.now();

    // Set when staff approve or reject the claim.
    private Long decidedByUserId;
    private String decidedByName;
    private LocalDateTime decidedAt;

    @Column(length = 1000)
    private String decisionNote;

    public enum ClaimType {
        MEDICAL, AUTO, HOME, LIFE
    }

    public enum ClaimStatus {
        SUBMITTED, UNDER_REVIEW, APPROVED, REJECTED, PAID;

        /** The statuses a claim may move to next. REJECTED and PAID are final. */
        public java.util.Set<ClaimStatus> next() {
            return switch (this) {
                case SUBMITTED -> java.util.EnumSet.of(UNDER_REVIEW, REJECTED);
                case UNDER_REVIEW -> java.util.EnumSet.of(APPROVED, REJECTED);
                case APPROVED -> java.util.EnumSet.of(PAID);
                case REJECTED, PAID -> java.util.EnumSet.noneOf(ClaimStatus.class);
            };
        }
    }
}