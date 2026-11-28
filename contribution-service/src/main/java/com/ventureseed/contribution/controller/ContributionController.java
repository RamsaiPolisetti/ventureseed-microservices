package com.ventureseed.contribution.controller;

import com.ventureseed.contribution.entity.Contribution;
import com.ventureseed.contribution.service.ContributionService;
import com.ventureseed.contribution.dto.ContributionRequest;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import jakarta.validation.Valid;
import org.springframework.security.core.Authentication;
import org.springframework.validation.annotation.Validated;

@RestController
@RequestMapping("/api/contributions")
@Validated
public class ContributionController {

    private final ContributionService contributionService;

    public ContributionController(ContributionService contributionService) {
        this.contributionService = contributionService;
    }

    @PostMapping
    public ResponseEntity<Contribution> createContribution(
            @Valid @RequestBody ContributionRequest contribution,
            Authentication authentication) {

        return ResponseEntity.status(201).body(
                contributionService.createContribution(contribution, currentUserId(authentication))
        );
    }

    @GetMapping
    public ResponseEntity<List<Contribution>> getAllContributions() {

        return ResponseEntity.ok(
                contributionService.getAllContributions()
        );
    }

    @GetMapping("/{id}")
    public ResponseEntity<Contribution> getContribution(
            @PathVariable Long id,
            Authentication authentication) {

        return ResponseEntity.ok(
                contributionService.getContributionById(id, currentUserId(authentication), isAdmin(authentication))
        );
    }

    @GetMapping("/campaign/{campaignId}")
    public ResponseEntity<List<Contribution>> getByCampaign(
            @PathVariable Long campaignId) {

        return ResponseEntity.ok(
                contributionService.getContributionsByCampaign(campaignId)
        );
    }

    @GetMapping("/backer/{backerId}")
    public ResponseEntity<List<Contribution>> getByBacker(
            @PathVariable Long backerId,
            Authentication authentication) {

        if (!isAdmin(authentication) && !backerId.equals(currentUserId(authentication))) {
            throw new org.springframework.web.server.ResponseStatusException(org.springframework.http.HttpStatus.FORBIDDEN, "You can view only your own contributions");
        }

        return ResponseEntity.ok(
                contributionService.getContributionsByBacker(backerId)
        );
    }

    private Long currentUserId(Authentication authentication) {
        if (authentication == null || !(authentication.getDetails() instanceof Long userId)) {
            throw new org.springframework.web.server.ResponseStatusException(org.springframework.http.HttpStatus.UNAUTHORIZED, "Valid user identity is required");
        }
        return userId;
    }

    private boolean isAdmin(Authentication authentication) {
        return authentication.getAuthorities().stream()
                .anyMatch(authority -> authority.getAuthority().equals("ROLE_ADMIN"));
    }
}
