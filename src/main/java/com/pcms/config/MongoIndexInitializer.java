package com.pcms.config;

import org.bson.Document;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.data.domain.Sort;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.index.Index;
import org.springframework.data.mongodb.core.index.PartialIndexFilter;
import org.springframework.stereotype.Component;

/**
 * Creates partial unique indexes and query indexes that cannot be expressed
 * cleanly with simple field-level annotations alone.
 */
@Component
@ConditionalOnProperty(name = "app.mongodb.init-indexes", havingValue = "true", matchIfMissing = true)
public class MongoIndexInitializer implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(MongoIndexInitializer.class);

    private final MongoTemplate mongoTemplate;

    public MongoIndexInitializer(MongoTemplate mongoTemplate) {
        this.mongoTemplate = mongoTemplate;
    }

    @Override
    public void run(ApplicationArguments args) {
        try {
            createPatientVisitIndexes();
            createPatientAssignmentIndexes();
            createVitalSignIndexes();
            log.info("MongoDB indexes ensured successfully");
        } catch (Exception ex) {
            log.warn("Could not initialize MongoDB indexes on startup: {}", ex.getMessage());
        }
    }

    private void createPatientVisitIndexes() {
        var ops = mongoTemplate.indexOps("patient_visits");

        // At most one ADMITTED visit per patient
        ops.createIndex(new Index()
                .on("patientId", Sort.Direction.ASC)
                .unique()
                .partial(PartialIndexFilter.of(new Document("status", "ADMITTED")))
                .named("uniq_active_visit_per_patient"));

        ops.createIndex(new Index()
                .on("patientId", Sort.Direction.ASC)
                .on("admissionDate", Sort.Direction.DESC)
                .named("idx_visit_patient_admission_date"));
    }

    private void createPatientAssignmentIndexes() {
        var ops = mongoTemplate.indexOps("patient_assignments");

        // Prevent duplicate ACTIVE assignments for the same user and admission
        ops.createIndex(new Index()
                .on("visitId", Sort.Direction.ASC)
                .on("userId", Sort.Direction.ASC)
                .unique()
                .partial(PartialIndexFilter.of(new Document("status", "ACTIVE")))
                .named("uniq_active_assignment_visit_user"));

        ops.createIndex(new Index()
                .on("userId", Sort.Direction.ASC)
                .on("status", Sort.Direction.ASC)
                .named("idx_assignment_user_status"));

        ops.createIndex(new Index()
                .on("patientId", Sort.Direction.ASC)
                .on("status", Sort.Direction.ASC)
                .named("idx_assignment_patient_status"));
    }

    private void createVitalSignIndexes() {
        var ops = mongoTemplate.indexOps("vital_signs");

        ops.createIndex(new Index()
                .on("patientId", Sort.Direction.ASC)
                .on("measuredAt", Sort.Direction.DESC)
                .named("idx_vital_patient_measured_at"));

        ops.createIndex(new Index()
                .on("patientId", Sort.Direction.ASC)
                .on("type", Sort.Direction.ASC)
                .on("measuredAt", Sort.Direction.DESC)
                .named("idx_vital_patient_type_measured_at"));

        ops.createIndex(new Index()
                .on("visitId", Sort.Direction.ASC)
                .on("measuredAt", Sort.Direction.DESC)
                .named("idx_vital_visit_measured_at"));
    }
}
