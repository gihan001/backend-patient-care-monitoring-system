package com.pcms.patient.repository;

import com.pcms.patient.model.Patient;
import org.springframework.data.mongodb.repository.MongoRepository;

import java.util.List;

public interface PatientRepository extends MongoRepository<Patient, String> {

    List<Patient> findByFullNameContainingIgnoreCase(String fullName);

    List<Patient> findByPatientIdContainingIgnoreCase(String patientId);

}