package com.mutamar.identity;

public record UserRoleAssignmentResponse(Long id, Long userId, Role role, ScopeType scopeType, Long scopeId, UserRoleStatus status) {

    public static UserRoleAssignmentResponse from(UserRoleAssignment a) {
        return new UserRoleAssignmentResponse(
                a.getId(),
                a.getUser().getId(),
                a.getRole(),
                a.getScopeType(),
                a.getScopeId(),
                a.getStatus());
    }
}
