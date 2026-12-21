package frontierstories.common.config;

import com.google.gson.JsonPrimitive;

import java.math.BigDecimal;
import java.util.List;

public record WorldGeneration(List<String> keys, Integer count, JsonPrimitive density) {
    public WorldGeneration {
        keys = List.copyOf(keys);
        if (keys.isEmpty() || keys.stream().anyMatch(String::isBlank)) {
            throw new IllegalArgumentException("Missing template keys");
        }
        if ((count == null) == (density == null) || count != null && count < 0) {
            throw new IllegalArgumentException("Expected either count or density for " + keys);
        }
        if (density != null && (!density.isNumber() || density.getAsDouble() < 0 || density.getAsDouble() > 100)) {
            throw new IllegalArgumentException("Invalid density for " + keys);
        }
    }

    public long limit(long area) {
        if (count != null) return count;
        return density.getAsBigDecimal().movePointLeft(2).multiply(BigDecimal.valueOf(area)).longValue();
    }

    public static List<WorldGeneration> load() {
        return List.of(JsonSettings.load("/data/world-generation.json", WorldGeneration[].class));
    }
}
