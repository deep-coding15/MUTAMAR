package com.mutamar.identity;

import com.mutamar.common.exception.ForbiddenException;
import com.mutamar.common.exception.ResourceNotFoundException;
import com.mutamar.common.exception.ValidationException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class UserRoleAssignmentService {

    private final UserRoleAssignmentRepository assignmentRepository;

    @Transactional
    public void acceptReviewerInvitation(Long currentUserId, Long assignmentId) {
        UserRoleAssignment assignment = assignmentRepository.findById(assignmentId)
                .orElseThrow(() -> new ResourceNotFoundException("Assignment not found: " + assignmentId));

        if (!assignment.getUser().getId().equals(currentUserId)) {
            throw new ForbiddenException("This assignment does not belong to you");
        }

        if (assignment.getStatus() != UserRoleStatus.PENDING) {
            throw new ValidationException("Assignment status must be PENDING to accept");
        }

        assignment.setStatus(UserRoleStatus.ACTIVE);
        assignmentRepository.save(assignment);
    }

    @Transactional
    public void declineReviewerInvitation(Long currentUserId, Long assignmentId) {
        UserRoleAssignment assignment = assignmentRepository.findById(assignmentId)
                .orElseThrow(() -> new ResourceNotFoundException("Assignment not found: " + assignmentId));

        if (!assignment.getUser().getId().equals(currentUserId)) {
            throw new ForbiddenException("This assignment does not belong to you");
        }

        if (assignment.getStatus() != UserRoleStatus.PENDING) {
            throw new ValidationException("Assignment status must be PENDING to decline");
        }

        assignment.setStatus(UserRoleStatus.DECLINED);
        assignmentRepository.save(assignment);
    }
}
