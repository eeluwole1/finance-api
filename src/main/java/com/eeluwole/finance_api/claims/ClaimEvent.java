package com.eeluwole.finance_api.claims;

import jakarta.persistence.*;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;
import java.time.LocalDateTime;

/**
 * One step in a claim's history: who moved it to which status, when,
 * and with what note. Written on submit and on every status change.
 */
@Data
@NoArgsConstructor
@Entity
@Table(name = "claim_events")
public class ClaimEvent {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @EqualsAndHashCode.Exclude
    private Long id;

    @ManyToOne(optional = false)
    @JoinColumn(name = "claim_id", nullable = false)
    @EqualsAndHashCode.Exclude
    private Claim claim;

    @Enumerated(EnumType.STRING)
    private Claim.ClaimStatus status;

    private Long actorUserId;
    private String actorName;

    @Column(length = 1000)
    private String note;

    private LocalDateTime createdAt = LocalDateTime.now();
}
