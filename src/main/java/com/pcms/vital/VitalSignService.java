package com.pcms.vital;

import com.pcms.assignment.AssignmentStatus;
import com.pcms.assignment.PatientAssignmentRepository;
import com.pcms.common.ConflictException;
import com.pcms.common.ForbiddenActionException;
import com.pcms.common.ResourceNotFoundException;
import com.pcms.patient.PatientRepository;
import com.pcms.security.SecurityUtils;
import com.pcms.visit.PatientVisit;
import com.pcms.visit.PatientVisitRepository;
import com.pcms.visit.VisitStatus;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import org.springframework.stereotype.Service;

@Service
public class VitalSignService {

    private static final Duration MAX_FUTURE_SKEW = Duration.ofMinutes(5);

    private final VitalSignRepository vitalSignRepository;
    private final PatientRepository patientRepository;
    private final PatientVisitRepository visitRepository;
    private final PatientAssignmentRepository assignmentRepository;

    public VitalSignService(
            VitalSignRepository vitalSignRepository,
            PatientRepository patientRepository,
            PatientVisitRepository visitRepository,
            PatientAssignmentRepository assignmentRepository
    ) {
        this.vitalSignRepository = vitalSignRepository;
        this.patientRepository = patientRepository;
        this.visitRepository = visitRepository;
        this.assignmentRepository = assignmentRepository;
    }

    public VitalSignResponse recordVitalSign(RecordVitalSignRequest request) {
        String currentUserId = SecurityUtils.getCurrentUserId();
        String patientId = request.patientId().trim();
        String visitId = request.visitId().trim();

        if (!patientRepository.existsById(patientId)) {
            throw new ResourceNotFoundException("Patient not found");
        }

        PatientVisit visit = visitRepository.findById(visitId)
                .orElseThrow(() -> new ResourceNotFoundException("Admission not found"));

        if (!visit.getPatientId().equals(patientId)) {
            throw new IllegalArgumentException("Admission does not belong to the specified patient");
        }

        if (visit.getStatus() != VisitStatus.ADMITTED) {
            throw new ConflictException("Cannot record vital signs for a discharged admission");
        }

        boolean isAssigned = assignmentRepository.existsByVisitIdAndUserIdAndStatus(
                visitId, currentUserId, AssignmentStatus.ACTIVE
        );
        if (!isAssigned) {
            throw new ForbiddenActionException("You are not actively assigned to this patient's admission");
        }

        validateMeasurement(request);

        Instant now = Instant.now();
        Instant measuredAt = request.measuredAt() != null ? request.measuredAt() : now;
        if (measuredAt.isAfter(now.plus(MAX_FUTURE_SKEW))) {
            throw new IllegalArgumentException("Measurement timestamp cannot be in the future");
        }

        VitalSign vital = new VitalSign();
        vital.setPatientId(patientId);
        vital.setVisitId(visitId);
        vital.setRecordedBy(currentUserId);
        vital.setType(request.type());
        vital.setUnit(request.type().getUnit());
        if (request.type() == VitalSignType.BLOOD_PRESSURE) {
            vital.setSystolic(request.systolic());
            vital.setDiastolic(request.diastolic());
        } else {
            vital.setValue(request.value());
        }
        vital.setMeasuredAt(measuredAt);
        vital.setRecordedAt(now);
        vital.setStatus(VitalSignStatus.VALID);

        return VitalSignResponse.from(vitalSignRepository.save(vital));
    }

    public VitalSignResponse getVitalSignById(String id) {
        VitalSign vital = vitalSignRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Vital-sign record not found"));

        String currentUserId = SecurityUtils.getCurrentUserId();
        if (!assignmentRepository.existsByVisitIdAndUserId(vital.getVisitId(), currentUserId)) {
            throw new ForbiddenActionException("You do not have access to this vital-sign record");
        }

        return VitalSignResponse.from(vital);
    }

    public List<VitalSignResponse> getPatientVitalHistory(
            String patientId,
            VitalSignType type,
            Instant from,
            Instant to
    ) {
        ensurePatientReadAccess(patientId);

        if (from != null && to != null && from.isAfter(to)) {
            throw new IllegalArgumentException("'from' date cannot be after 'to' date");
        }

        List<VitalSign> records;
        if (from != null || to != null) {
            Instant effectiveFrom = from != null ? from : Instant.EPOCH;
            Instant effectiveTo = to != null ? to : Instant.now().plus(MAX_FUTURE_SKEW);
            if (type != null) {
                records = vitalSignRepository.findByPatientIdAndTypeAndMeasuredAtBetweenOrderByMeasuredAtDesc(
                        patientId, type, effectiveFrom, effectiveTo
                );
            } else {
                records = vitalSignRepository.findByPatientIdAndMeasuredAtBetweenOrderByMeasuredAtDesc(
                        patientId, effectiveFrom, effectiveTo
                );
            }
        } else {
            if (type != null) {
                records = vitalSignRepository.findByPatientIdAndTypeOrderByMeasuredAtDesc(patientId, type);
            } else {
                records = vitalSignRepository.findByPatientIdOrderByMeasuredAtDesc(patientId);
            }
        }

        return records.stream()
                .map(VitalSignResponse::from)
                .toList();
    }

    public List<VitalSignResponse> getLatestVitalSigns(String patientId) {
        ensurePatientReadAccess(patientId);

        List<VitalSignResponse> latest = new ArrayList<>();
        for (VitalSignType type : VitalSignType.values()) {
            vitalSignRepository
                    .findFirstByPatientIdAndTypeAndStatusOrderByMeasuredAtDesc(
                            patientId, type, VitalSignStatus.VALID
                    )
                    .map(VitalSignResponse::from)
                    .ifPresent(latest::add);
        }
        return latest;
    }

    private void ensurePatientReadAccess(String patientId) {
        if (!patientRepository.existsById(patientId)) {
            throw new ResourceNotFoundException("Patient not found");
        }
        String currentUserId = SecurityUtils.getCurrentUserId();
        if (!assignmentRepository.existsByPatientIdAndUserId(patientId, currentUserId)) {
            throw new ForbiddenActionException("You do not have access to this patient's vital signs");
        }
    }

    private void validateMeasurement(RecordVitalSignRequest request) {
        VitalSignType type = request.type();

        if (type == VitalSignType.BLOOD_PRESSURE) {
            if (request.systolic() == null || request.diastolic() == null) {
                throw new IllegalArgumentException("Blood pressure requires both systolic and diastolic values");
            }
            if (request.value() != null) {
                throw new IllegalArgumentException("Blood pressure must use systolic and diastolic instead of value");
            }
            if (request.systolic() < 40 || request.systolic() > 300) {
                throw new IllegalArgumentException("Systolic blood pressure must be between 40 and 300 mmHg");
            }
            if (request.diastolic() < 20 || request.diastolic() > 200) {
                throw new IllegalArgumentException("Diastolic blood pressure must be between 20 and 200 mmHg");
            }
            if (request.systolic() <= request.diastolic()) {
                throw new IllegalArgumentException("Systolic blood pressure must be greater than diastolic");
            }
            return;
        }

        if (request.value() == null) {
            throw new IllegalArgumentException(type.name() + " requires a numeric value");
        }
        if (request.systolic() != null || request.diastolic() != null) {
            throw new IllegalArgumentException(type.name() + " must not include systolic or diastolic values");
        }
        if (Double.isNaN(request.value()) || Double.isInfinite(request.value())) {
            throw new IllegalArgumentException("Vital-sign value must be a valid finite number");
        }

        switch (type) {
            case HEART_RATE -> validateRange(request.value(), 20, 300, "Heart rate must be between 20 and 300 bpm");
            case TEMPERATURE -> validateRange(request.value(), 25.0, 45.0, "Temperature must be between 25.0 and 45.0 °C");
            case OXYGEN_SATURATION -> validateRange(request.value(), 0.0, 100.0, "Oxygen saturation must be between 0 and 100 %");
            case RESPIRATORY_RATE -> validateRange(request.value(), 4, 80, "Respiratory rate must be between 4 and 80 breaths/min");
            default -> throw new IllegalArgumentException("Unsupported vital-sign type");
        }
    }

    private void validateRange(double value, double min, double max, String message) {
        if (value < min || value > max) {
            throw new IllegalArgumentException(message);
        }
    }
}
