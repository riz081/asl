package com.inspection.domain;

import java.io.InputStream;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

import jakarta.annotation.PostConstruct;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;

/**
 * Checklist dimuat dari checklist.json di classpath sebagai data konfigurasi,
 * bukan sebagai kolom tabel. Satu instance per aplikasi.
 */
@ApplicationScoped
public class Checklist {

    public static final String ENGINE_SECTION = "ENGINE";

    public record Point(String pointCode, String section, String label) {
    }

    @Inject
    ObjectMapper objectMapper;

    private final Map<String, List<Point>> pointsByVehicleType = new LinkedHashMap<>();
    private final Map<String, Point> pointsByCode = new LinkedHashMap<>();

    @PostConstruct
    void load() {
        try (InputStream stream = Thread.currentThread().getContextClassLoader()
                .getResourceAsStream("checklist.json")) {
            if (stream == null) {
                throw new IllegalStateException("checklist.json tidak ditemukan di classpath");
            }
            JsonNode root = objectMapper.readTree(stream);
            root.path("vehicle_types").fields().forEachRemaining(vehicleType -> {
                List<Point> points = new ArrayList<>();
                vehicleType.getValue().forEach(node -> {
                    Point point = new Point(
                            node.path("point_code").asText(),
                            node.path("section").asText(),
                            node.path("label").asText());
                    points.add(point);
                    pointsByCode.putIfAbsent(point.pointCode(), point);
                });
                pointsByVehicleType.put(vehicleType.getKey(), List.copyOf(points));
            });
        } catch (Exception e) {
            throw new IllegalStateException("Gagal memuat checklist.json", e);
        }
    }

    public List<Point> pointsFor(String vehicleType) {
        return pointsByVehicleType.getOrDefault(vehicleType, List.of());
    }

    public Optional<Point> point(String pointCode) {
        return Optional.ofNullable(pointsByCode.get(pointCode));
    }

    public boolean isEnginePoint(String pointCode) {
        return point(pointCode).map(p -> ENGINE_SECTION.equals(p.section())).orElse(false);
    }
}