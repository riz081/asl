package com.inspection.service;

import java.time.Instant;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.jboss.logging.Logger;
import org.bson.Document;

import com.inspection.dto.AuditLogResponse;
import com.mongodb.client.MongoClient;
import com.mongodb.client.MongoCollection;
import com.mongodb.client.model.Sorts;

import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import org.eclipse.microprofile.config.inject.ConfigProperty;

/** Append-only audit log MongoDB. Tidak pernah update/delete dokumen audit. */
@ApplicationScoped
public class AuditService {

    private static final String COLLECTION = "inspection_audits";
    private static final Logger LOG = Logger.getLogger(AuditService.class);

    @Inject
    MongoClient mongoClient;

    @ConfigProperty(name = "quarkus.mongodb.database")
    String database;

    public void append(Long inspectionId, String action, String fromStatus, String toStatus,
            String actor, Map<String, Object> meta) {
        Document document = new Document("inspection_id", inspectionId)
                .append("action", action)
                .append("from_status", fromStatus)
                .append("to_status", toStatus)
                .append("actor", actor)
                .append("at", Instant.now())
                .append("meta", meta == null ? Map.of() : meta);
        collection().insertOne(document);
    }

    /** MongoDB tidak ikut transaksi PostgreSQL; kegagalan audit tidak membatalkan data utama. */
    public void appendBestEffort(Long inspectionId, String action, String fromStatus, String toStatus,
            String actor, Map<String, Object> meta) {
        try {
            append(inspectionId, action, fromStatus, toStatus, actor, meta);
        } catch (RuntimeException exception) {
            LOG.errorv(exception, "Audit write failed after PostgreSQL commit for inspection_id={0}", inspectionId);
        }
    }

    public List<AuditLogResponse> findByInspectionId(Long inspectionId) {
        List<AuditLogResponse> logs = new ArrayList<>();
        collection().find(new Document("inspection_id", inspectionId))
                .sort(Sorts.ascending("at", "_id"))
                .forEach(document -> logs.add(toResponse(document)));
        return logs;
    }

    private MongoCollection<Document> collection() {
        return mongoClient.getDatabase(database).getCollection(COLLECTION);
    }

    @SuppressWarnings("unchecked")
    private AuditLogResponse toResponse(Document document) {
        Object rawMeta = document.get("meta");
        Map<String, Object> meta = rawMeta instanceof Document nested
                ? new LinkedHashMap<>(nested)
                : rawMeta instanceof Map<?, ?> map
                        ? map.entrySet().stream().collect(java.util.stream.Collectors.toMap(
                                entry -> String.valueOf(entry.getKey()),
                                Map.Entry::getValue,
                                (left, right) -> right,
                                LinkedHashMap::new))
                        : Map.of();
        return new AuditLogResponse(
                document.getLong("inspection_id"),
                document.getString("action"),
                document.getString("from_status"),
                document.getString("to_status"),
                document.getString("actor"),
                document.getDate("at").toInstant(),
                meta);
    }
}
