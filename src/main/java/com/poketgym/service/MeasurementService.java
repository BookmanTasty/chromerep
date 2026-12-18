package com.poketgym.service;

import com.poketgym.model.BodyMeasurement;
import com.poketgym.repository.MeasurementRepository;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;

import java.time.Instant;
import java.time.LocalDate;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Function;

@ApplicationScoped
public class MeasurementService {

    @Inject
    MeasurementRepository measurementRepository;

    public record CreateMeasurementRequest(
            String measuredAt,
            Double weightKg,
            Double heightCm,
            Double abdomenCm,
            Double waistCm,
            Double chestCm,
            Double hipsCm,
            Double neckCm,
            Double leftArmCm,
            Double rightArmCm,
            Double leftThighCm,
            Double rightThighCm,
            Double leftCalfCm,
            Double rightCalfCm,
            String notes
    ) {}

    public BodyMeasurement recordMeasurement(String userId, CreateMeasurementRequest req) {
        if (req.weightKg() == null && req.heightCm() == null && req.abdomenCm() == null
                && req.waistCm() == null && req.chestCm() == null && req.hipsCm() == null
                && req.neckCm() == null && req.leftArmCm() == null && req.rightArmCm() == null
                && req.leftThighCm() == null && req.rightThighCm() == null
                && req.leftCalfCm() == null && req.rightCalfCm() == null) {
            throw new IllegalArgumentException("Introduce al menos una medida corporal o peso/altura.");
        }

        // Reuse last known height if user only logs weight
        Double heightCm = req.heightCm();
        if (heightCm == null) {
            var previous = measurementRepository.findByUser(userId, 20);
            heightCm = previous.stream()
                    .map(BodyMeasurement::heightCm)
                    .filter(h -> h != null && h > 0)
                    .findFirst()
                    .orElse(null);
        }

        Double bmi = null;
        if (req.weightKg() != null && req.weightKg() > 0 && heightCm != null && heightCm > 0) {
            double meters = heightCm / 100.0;
            bmi = Math.round((req.weightKg() / (meters * meters)) * 10.0) / 10.0;
        }

        String measuredAt = (req.measuredAt() == null || req.measuredAt().isBlank())
                ? LocalDate.now().toString()
                : req.measuredAt().trim();

        BodyMeasurement m = new BodyMeasurement(
                UUID.randomUUID().toString(),
                userId,
                measuredAt,
                req.weightKg(),
                heightCm,
                bmi,
                req.abdomenCm(),
                req.waistCm(),
                req.chestCm(),
                req.hipsCm(),
                req.neckCm(),
                req.leftArmCm(),
                req.rightArmCm(),
                req.leftThighCm(),
                req.rightThighCm(),
                req.leftCalfCm(),
                req.rightCalfCm(),
                req.notes() == null ? null : req.notes().trim(),
                Instant.now().toString()
        );
        measurementRepository.insert(m);
        return m;
    }

    public List<BodyMeasurement> listMeasurements(String userId, int limit) {
        return measurementRepository.findByUser(userId, limit);
    }

    public Map<String, Object> computeBodyProgress(String userId, int limit) {
        int safeLimit = Math.min(Math.max(limit, 1), 100);
        List<BodyMeasurement> recent = measurementRepository.findByUser(userId, safeLimit);
        List<BodyMeasurement> allHistory = safeLimit >= 100 ? recent : measurementRepository.findByUser(userId, 100);

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("count", recent.size());
        result.put("totalHistoryCount", allHistory.size());

        if (recent.isEmpty()) {
            result.put("latest", null);
            result.put("bmiCategory", null);
            result.put("deltasVsPrevious", Map.of());
            result.put("deltasVsFirst", Map.of());
            result.put("measurements", recent);
            return result;
        }

        BodyMeasurement latest = recent.getFirst();
        result.put("latest", latest);
        result.put("bmiCategory", classifyBmi(latest.bmi()));
        result.put("deltasVsPrevious", computeMetricDeltas(allHistory, false));
        result.put("deltasVsFirst", computeMetricDeltas(allHistory, true));
        result.put("measurements", recent);
        return result;
    }

    private static String classifyBmi(Double bmi) {
        if (bmi == null) return null;
        if (bmi < 18.5) return "Bajo peso";
        if (bmi < 25.0) return "Normal";
        if (bmi < 30.0) return "Sobrepeso";
        return "Obesidad";
    }

    private static Map<String, Double> computeMetricDeltas(List<BodyMeasurement> descHistory, boolean vsOldest) {
        Map<String, Double> deltas = new LinkedHashMap<>();
        if (descHistory.size() < 2) return deltas;

        addDelta(deltas, "weightKg", descHistory, BodyMeasurement::weightKg, vsOldest);
        addDelta(deltas, "bmi", descHistory, BodyMeasurement::bmi, vsOldest);
        addDelta(deltas, "abdomenCm", descHistory, BodyMeasurement::abdomenCm, vsOldest);
        addDelta(deltas, "waistCm", descHistory, BodyMeasurement::waistCm, vsOldest);
        addDelta(deltas, "chestCm", descHistory, BodyMeasurement::chestCm, vsOldest);
        addDelta(deltas, "hipsCm", descHistory, BodyMeasurement::hipsCm, vsOldest);
        addDelta(deltas, "neckCm", descHistory, BodyMeasurement::neckCm, vsOldest);
        addDelta(deltas, "leftArmCm", descHistory, BodyMeasurement::leftArmCm, vsOldest);
        addDelta(deltas, "rightArmCm", descHistory, BodyMeasurement::rightArmCm, vsOldest);
        addDelta(deltas, "leftThighCm", descHistory, BodyMeasurement::leftThighCm, vsOldest);
        addDelta(deltas, "rightThighCm", descHistory, BodyMeasurement::rightThighCm, vsOldest);
        addDelta(deltas, "leftCalfCm", descHistory, BodyMeasurement::leftCalfCm, vsOldest);
        addDelta(deltas, "rightCalfCm", descHistory, BodyMeasurement::rightCalfCm, vsOldest);
        return deltas;
    }

    private static void addDelta(
            Map<String, Double> deltas,
            String key,
            List<BodyMeasurement> descHistory,
            Function<BodyMeasurement, Double> getter,
            boolean vsOldest
    ) {
        Double latestVal = null;
        int latestIdx = -1;
        for (int i = 0; i < descHistory.size(); i++) {
            Double v = getter.apply(descHistory.get(i));
            if (v != null) {
                latestVal = v;
                latestIdx = i;
                break;
            }
        }
        if (latestVal == null) return;

        Double compareVal = null;
        if (vsOldest) {
            for (int i = descHistory.size() - 1; i > latestIdx; i--) {
                Double v = getter.apply(descHistory.get(i));
                if (v != null) {
                    compareVal = v;
                    break;
                }
            }
        } else {
            for (int i = latestIdx + 1; i < descHistory.size(); i++) {
                Double v = getter.apply(descHistory.get(i));
                if (v != null) {
                    compareVal = v;
                    break;
                }
            }
        }
        if (compareVal != null) {
            double delta = Math.round((latestVal - compareVal) * 100.0) / 100.0;
            deltas.put(key, delta);
        }
    }

    public boolean deleteMeasurement(String userId, String id) {
        return measurementRepository.deleteById(userId, id);
    }
}
