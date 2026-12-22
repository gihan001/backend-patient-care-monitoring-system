package com.pcms.patient;

import java.util.Collection;
import java.util.List;
import java.util.Optional;
import org.springframework.data.mongodb.repository.MongoRepository;

public interface PatientRepository extends MongoRepository<Patient, String> {

    Optional<Patient> findByPatientId(String patientId);

    boolean existsByPatientId(String patientId);

    List<Patient> findByFullNameContainingIgnoreCase(String fullName);

    List<Patient> findByIdIn(Collection<String> ids);

    List<Patient> findByIdInAndFullNameContainingIgnoreCase(Collection<String> ids, String fullName);

    Optional<Patient> findByPatientIdAndIdIn(String patientId, Collection<String> ids);
}
