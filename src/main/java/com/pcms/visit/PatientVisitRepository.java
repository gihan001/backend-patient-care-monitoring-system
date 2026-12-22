package com.pcms.visit;

import java.util.List;
import java.util.Optional;
import org.springframework.data.mongodb.repository.MongoRepository;

public interface PatientVisitRepository extends MongoRepository<PatientVisit, String> {

    boolean existsByVisitId(String visitId);

    boolean existsByPatientIdAndStatus(String patientId, VisitStatus status);

    Optional<PatientVisit> findByPatientIdAndStatus(String patientId, VisitStatus status);

    List<PatientVisit> findByPatientIdOrderByAdmissionDateDesc(String patientId);
}
