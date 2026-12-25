
package com.pcms.assignment.repository;

import com.pcms.assignment.model.Assignment;
import org.springframework.data.mongodb.repository.MongoRepository;

import java.util.List;

public interface AssignmentRepository extends MongoRepository<Assignment, String> {

    List<Assignment> findByPatientId(String patientId);

    List<Assignment> findByStaffId(String staffId);

    boolean existsByVisitIdAndUserIdAndRole(
            String visitId,
            String userId,
            String role
    );
}
