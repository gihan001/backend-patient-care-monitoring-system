package com.pcms.visit.repository;

import com.pcms.visit.model.Visit;
import org.springframework.data.mongodb.repository.MongoRepository;

import java.util.List;

public interface VisitRepository extends MongoRepository<Visit, String> {

    List<Visit> findByPatientId(String patientId);

    boolean existsByPatientIdAndStatus(
            String patientId,
            String status
    );
}