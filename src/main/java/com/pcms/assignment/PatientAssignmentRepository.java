package com.pcms.assignment;

import java.util.List;
import org.springframework.data.mongodb.repository.MongoRepository;

public interface PatientAssignmentRepository extends MongoRepository<PatientAssignment, String> {

    boolean existsByVisitIdAndUserIdAndStatus(String visitId, String userId, AssignmentStatus status);

    boolean existsByVisitIdAndUserId(String visitId, String userId);

    boolean existsByPatientIdAndUserIdAndStatus(String patientId, String userId, AssignmentStatus status);

    boolean existsByPatientIdAndUserId(String patientId, String userId);

    List<PatientAssignment> findByUserIdAndStatus(String userId, AssignmentStatus status);

    List<PatientAssignment> findByUserId(String userId);

    List<PatientAssignment> findByVisitId(String visitId);

    List<PatientAssignment> findByPatientId(String patientId);
}
