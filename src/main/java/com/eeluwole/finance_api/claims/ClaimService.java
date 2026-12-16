package com.eeluwole.finance_api.claims;

import com.eeluwole.finance_api.auth.User;
import com.eeluwole.finance_api.client.Client;
import com.eeluwole.finance_api.client.ClientAccessGuard;
import com.eeluwole.finance_api.claims.dto.CreateClaimRequest;
import com.eeluwole.finance_api.claims.dto.ClaimEventResponse;
import com.eeluwole.finance_api.claims.dto.ClaimResponse;
import com.eeluwole.finance_api.policy.Policy;
import com.eeluwole.finance_api.policy.PolicyRepository;
import com.eeluwole.finance_api.common.ResourceNotFoundException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.time.LocalDateTime;
import java.util.List;

@Service
@SuppressWarnings("null")
public class ClaimService {

    private final ClaimRepository claimRepository;
    private final PolicyRepository policyRepository;
    private final ClaimEventRepository claimEventRepository;
    private final ClientAccessGuard clientAccessGuard;

    public ClaimService(ClaimRepository claimRepository,
            PolicyRepository policyRepository,
            ClaimEventRepository claimEventRepository,
            ClientAccessGuard clientAccessGuard) {
        this.claimRepository = claimRepository;
        this.policyRepository = policyRepository;
        this.claimEventRepository = claimEventRepository;
        this.clientAccessGuard = clientAccessGuard;
    }

    public List<ClaimResponse> getAllClaims(User currentUser) {
        return claimRepository.findAll().stream()
                .filter(c -> clientAccessGuard.owns(c.getClient(), currentUser))
                .map(this::toResponse).toList();
    }

    public ClaimResponse getClaimById(Long id, User currentUser) {
        Claim claim = claimRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Claim not found with id: " + id));
        clientAccessGuard.assertOwnership(claim.getClient(), currentUser);
        return toResponse(claim, true);
    }

    public List<ClaimResponse> getClaimsByClient(Long clientId, User currentUser) {
        clientAccessGuard.requireOwnedClient(clientId, currentUser);
        return claimRepository.findByClientId(clientId).stream().map(this::toResponse).toList();
    }

    public List<ClaimResponse> getClaimsByPolicy(Long policyId, User currentUser) {
        Policy policy = policyRepository.findById(policyId)
                .orElseThrow(() -> new ResourceNotFoundException("Policy not found with id: " + policyId));
        clientAccessGuard.assertOwnership(policy.getClient(), currentUser);
        return claimRepository.findByPolicyId(policyId).stream().map(this::toResponse).toList();
    }

    public List<ClaimResponse> getClaimsByStatus(Claim.ClaimStatus status, User currentUser) {
        return claimRepository.findByStatus(status).stream()
                .filter(c -> clientAccessGuard.owns(c.getClient(), currentUser))
                .map(this::toResponse).toList();
    }

    @Transactional
    public ClaimResponse createClaim(CreateClaimRequest request, User currentUser) {
        Client client = clientAccessGuard.requireOwnedClient(request.getClientId(), currentUser);

        Policy policy = policyRepository.findById(request.getPolicyId())
                .orElseThrow(() -> new ResourceNotFoundException("Policy not found with id: " + request.getPolicyId()));
        // A claim can only be filed on one of the client's own policies.
        if (policy.getClient() == null || !client.getId().equals(policy.getClient().getId())) {
            throw new ResourceNotFoundException("Policy not found with id: " + request.getPolicyId());
        }
        if (policy.getStatus() != Policy.PolicyStatus.ACTIVE) {
            throw new IllegalStateException("Claims can only be filed on an active policy.");
        }

        Claim claim = new Claim();
        claim.setClient(client);
        claim.setPolicy(policy);
        claim.setType(request.getType());
        claim.setAmount(request.getAmount());
        claim.setDescription(request.getDescription());

        Claim saved = claimRepository.save(claim);
        recordEvent(saved, Claim.ClaimStatus.SUBMITTED, null, currentUser);
        return toResponse(saved, true);
    }

    /**
     * Staff move a claim along its workflow:
     * SUBMITTED -> UNDER_REVIEW or REJECTED, UNDER_REVIEW -> APPROVED or REJECTED,
     * APPROVED -> PAID. A rejection needs a note so the client sees the reason.
     * Approvals and rejections record who decided and when.
     */
    @Transactional
    public ClaimResponse updateClaimStatus(Long id, Claim.ClaimStatus status, String note, User currentUser) {
        clientAccessGuard.requireStaff(currentUser);
        Claim claim = claimRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Claim not found with id: " + id));

        Claim.ClaimStatus current = claim.getStatus();
        if (!current.next().contains(status)) {
            throw new IllegalStateException("A " + label(current) + " claim can't be moved to " + label(status) + ".");
        }
        String trimmed = note == null || note.isBlank() ? null : note.trim();
        if (status == Claim.ClaimStatus.REJECTED && trimmed == null) {
            throw new IllegalArgumentException("Add a note explaining why the claim is rejected.");
        }
        if (trimmed != null && trimmed.length() > 1000) {
            throw new IllegalArgumentException("Keep the note under 1,000 characters.");
        }

        claim.setStatus(status);
        if (status == Claim.ClaimStatus.APPROVED || status == Claim.ClaimStatus.REJECTED) {
            claim.setDecidedByUserId(currentUser.getId());
            claim.setDecidedByName(fullName(currentUser));
            claim.setDecidedAt(LocalDateTime.now());
            claim.setDecisionNote(trimmed);
        }
        Claim saved = claimRepository.save(claim);
        recordEvent(saved, status, trimmed, currentUser);
        return toResponse(saved, true);
    }

    @Transactional
    public void deleteClaim(Long id, User currentUser) {
        clientAccessGuard.requireCanDelete(currentUser);
        Claim claim = claimRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Claim not found with id: " + id));
        clientAccessGuard.assertOwnership(claim.getClient(), currentUser);
        claimEventRepository.deleteAll(claimEventRepository.findByClaimIdOrderByCreatedAtAscIdAsc(id));
        claimRepository.deleteById(id);
    }

    private void recordEvent(Claim claim, Claim.ClaimStatus status, String note, User actor) {
        ClaimEvent event = new ClaimEvent();
        event.setClaim(claim);
        event.setStatus(status);
        event.setActorUserId(actor.getId());
        event.setActorName(fullName(actor));
        event.setNote(note);
        claimEventRepository.save(event);
    }

    private static String fullName(User user) {
        String name = ((user.getFirstName() == null ? "" : user.getFirstName()) + " "
                + (user.getLastName() == null ? "" : user.getLastName())).trim();
        return name.isEmpty() ? user.getEmail() : name;
    }

    private static String label(Claim.ClaimStatus status) {
        return status.name().toLowerCase().replace('_', ' ');
    }

    private ClaimResponse toResponse(Claim claim) {
        return toResponse(claim, false);
    }

    private ClaimResponse toResponse(Claim claim, boolean withHistory) {
        ClaimResponse response = new ClaimResponse();
        response.setId(claim.getId());
        response.setClientId(claim.getClient().getId());
        response.setClientName(claim.getClient().getFirstName()
                + " " + claim.getClient().getLastName());
        response.setPolicyId(claim.getPolicy().getId());
        response.setPolicyNumber(claim.getPolicy().getPolicyNumber());
        response.setType(claim.getType());
        response.setAmount(claim.getAmount());
        response.setDescription(claim.getDescription());
        response.setStatus(claim.getStatus());
        response.setCreatedAt(claim.getCreatedAt());
        response.setDecidedByName(claim.getDecidedByName());
        response.setDecidedAt(claim.getDecidedAt());
        response.setDecisionNote(claim.getDecisionNote());
        response.setNextStatuses(claim.getStatus() == null ? List.of() : List.copyOf(claim.getStatus().next()));
        if (withHistory && claim.getId() != null) {
            response.setHistory(claimEventRepository.findByClaimIdOrderByCreatedAtAscIdAsc(claim.getId()).stream()
                    .map(e -> new ClaimEventResponse(e.getStatus(), e.getActorName(), e.getNote(), e.getCreatedAt()))
                    .toList());
        }
        return response;
    }
}
