package com.pcms.patient.service;

import com.pcms.patient.model.Patient;
import com.pcms.patient.repository.PatientRepository;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Optional;

@Service
public class PatientService {

    private final PatientRepository patientRepository;

    public PatientService(PatientRepository patientRepository) {
        this.patientRepository = patientRepository;
    }

    // Register a new patient
    public Patient savePatient(Patient patient) {
        return patientRepository.save(patient);
    }

    // Get all patients
    public List<Patient> getAllPatients() {
        return patientRepository.findAll();
    }

    // Get patient by ID
    public Optional<Patient> getPatientById(String id) {
        return patientRepository.findById(id);
    }

    // Update patient details
    public Optional<Patient> updatePatient(String id, Patient updatedPatient) {

        return patientRepository.findById(id).map(patient -> {

            patient.setFirstName(updatedPatient.getFirstName());
            patient.setLastName(updatedPatient.getLastName());
            patient.setGender(updatedPatient.getGender());
            patient.setDateOfBirth(updatedPatient.getDateOfBirth());
            patient.setContactNumber(updatedPatient.getContactNumber());
            patient.setAddress(updatedPatient.getAddress());

            return patientRepository.save(patient);
        });
    }

    // Delete patient
    public void deletePatient(String id) {
        patientRepository.deleteById(id);
    }
}