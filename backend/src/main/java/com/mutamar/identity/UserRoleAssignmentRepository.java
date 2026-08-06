package com.mutamar.identity;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

import java.util.Optional;

public interface UserRoleAssignmentRepository extends JpaRepository<UserRoleAssignment, Long> {

    List<UserRoleAssignment> findByUserIdAndScopeTypeAndScopeId(Long userId, ScopeType scopeType, Long scopeId);

    Optional<UserRoleAssignment> findByUserIdAndRoleAndScopeTypeAndScopeId(Long userId, Role role, ScopeType scopeType, Long scopeId);

    boolean existsByUserIdAndRoleAndScopeTypeAndScopeId(Long userId, Role role, ScopeType scopeType, Long scopeId);

    boolean existsByUserIdAndScopeTypeAndScopeIdAndStatus(Long userId, ScopeType scopeType, Long scopeId, UserRoleStatus status);

    boolean existsByUserIdAndRoleAndScopeTypeAndScopeIdAndStatus(Long userId, Role role, ScopeType scopeType, Long scopeId, UserRoleStatus status);
}
