package com.mutamar.identity;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface UserRoleAssignmentRepository extends JpaRepository<UserRoleAssignment, Long> {

    List<UserRoleAssignment> findByUserIdAndScopeTypeAndScopeId(Long userId, ScopeType scopeType, Long scopeId);

    boolean existsByUserIdAndScopeTypeAndScopeIdAndStatus(Long userId, ScopeType scopeType, Long scopeId, UserRoleStatus status);

    boolean existsByUserIdAndRoleAndScopeTypeAndScopeIdAndStatus(Long userId, Role role, ScopeType scopeType, Long scopeId, UserRoleStatus status);
}
