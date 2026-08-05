package com.mutamar.identity;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class AuthorizationService {

    private final UserRoleAssignmentRepository assignmentRepository;

    public boolean hasActiveRole(Long userId, Role role, ScopeType scopeType, Long scopeId) {
        return assignmentRepository.existsByUserIdAndRoleAndScopeTypeAndScopeIdAndStatus(
                userId, role, scopeType, scopeId, UserRoleStatus.ACTIVE);
    }
}
