
package com.pcms.patient.service;

import com.pcms.patient.model.Patient;
import com.pcms.patient.repository.PatientRepository;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Service
public class PatientService {

    private final PatientRepository patientRepository;

    public PatientService(PatientRepository patientRepository) {
        this.patientRepository = patientRepository;
    }

    // Register a new patient
    public Patient savePatient(Patient patient) {

        String generatedId = UUID.randomUUID()
                .toString()
                .substring(0, 8)
                .toUpperCase();

        patient.setPatientId("PAT-" + generatedId);
        patient.setStatus("ACTIVE");

        Instant now = Instant.now();
        patient.setCreatedAt(now);
        patient.setUpdatedAt(now);

        return patientRepository.save(patient);
    }

    // Get all patients
    public List<Patient> getAllPatients() {
        return patientRepository.findAll();
    }

    // Search patients by name or patient ID
public List<Patient> searchPatients(String keyword) {

    List<Patient> patients =
            patientRepository.findByFullNameContainingIgnoreCase(keyword);

    patients.addAll(
            patientRepository.findByPatientIdContainingIgnoreCase(keyword)
    );

    return patients;
}
    // Get patient by ID
    public Optional<Patient> getPatientById(String id) {
        return patientRepository.findById(id);
    }

    // Update patient details
    public Optional<Patient> updatePatient(
            String id, Patient updatedPatient) {

        return patientRepository.findById(id).map(patient -> {

            patient.setFullName(updatedPatient.getFullName());
            patient.setDateOfBirth(updatedPatient.getDateOfBirth());
            patient.setGender(updatedPatient.getGender());
            patient.setContactNumber(updatedPatient.getContactNumber());
            patient.setAddress(updatedPatient.getAddress());
            patient.setEmergencyContact(updatedPatient.getEmergencyContact());

            patient.setUpdatedAt(Instant.now());

            return patientRepository.save(patient);
        });
    }

    // Delete patient
    public void deletePatient(String id) {
        patientRepository.deleteById(id);
    }
}
