package com.pcms.vital;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import org.springframework.data.mongodb.repository.MongoRepository;

public interface VitalSignRepository extends MongoRepository<VitalSign, String> {

    List<VitalSign> findByPatientIdOrderByMeasuredAtDesc(String patientId);

    List<VitalSign> findByPatientIdAndTypeOrderByMeasuredAtDesc(String patientId, VitalSignType type);

    List<VitalSign> findByPatientIdAndMeasuredAtBetweenOrderByMeasuredAtDesc(
            String patientId,
            Instant from,
            Instant to
    );

    List<VitalSign> findByPatientIdAndTypeAndMeasuredAtBetweenOrderByMeasuredAtDesc(
            String patientId,
            VitalSignType type,
            Instant from,
            Instant to
    );

    Optional<VitalSign> findFirstByPatientIdAndTypeAndStatusOrderByMeasuredAtDesc(
            String patientId,
            VitalSignType type,
            VitalSignStatus status
    );
}
