
package com.pcms.visit.service;

import com.pcms.visit.model.Visit;
import com.pcms.visit.repository.VisitRepository;
import com.pcms.common.ConflictException;

import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Optional;

@Service
public class VisitService {

    private final VisitRepository visitRepository;

    public VisitService(VisitRepository visitRepository) {
        this.visitRepository = visitRepository;
    }

    // Admit a patient
    public Visit admitPatient(Visit visit) {

        boolean alreadyAdmitted =
                visitRepository.existsByPatientIdAndStatus(
                        visit.getPatientId(),
                        "ADMITTED"
                );

        if (alreadyAdmitted) {
            throw new ConflictException(
                    "Patient is already admitted"
            );
        }

        visit.setStatus("ADMITTED");
        visit.setDischargeDate(null);

        return visitRepository.save(visit);
    }

    // Get all visits
    public List<Visit> getAllVisits() {
        return visitRepository.findAll();
    }

    // Get visit by ID
    public Optional<Visit> getVisitById(String id) {
        return visitRepository.findById(id);
    }

    // Get patient visit history
    public List<Visit> getPatientVisitHistory(String patientId) {
        return visitRepository.findByPatientId(patientId);
    }

    // Discharge a patient
    public Optional<Visit> dischargePatient(
            String id, String dischargeDate) {

        return visitRepository.findById(id).map(visit -> {

            visit.setDischargeDate(dischargeDate);
            visit.setStatus("DISCHARGED");

            return visitRepository.save(visit);
        });
    }

    // Delete a visit
    public void deleteVisit(String id) {
        visitRepository.deleteById(id);
    }
}