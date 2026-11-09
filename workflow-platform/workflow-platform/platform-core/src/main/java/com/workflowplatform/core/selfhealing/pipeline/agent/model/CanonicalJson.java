package com.workflowplatform.core.selfhealing.pipeline.agent.model;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * JSON canonical: key sắp xếp alphabet, không khoảng trắng, không tạo thứ tự mới.
 * Cùng dữ liệu → cùng bytes → prefix cache ổn định byte-for-byte.
 */
public final class CanonicalJson {
    private static final ObjectMapper M = new ObjectMapper();

    private CanonicalJson() {
    }

    public static String write(Object o) {
        if (o == null)
            return "{}";
        try {
            return M.writeValueAsString(sort(M.valueToTree(o)));
        } catch (Exception e) {
            return "{}";
        }
    }

    static JsonNode sort(JsonNode n) {
        if (n.isObject()) {
            ObjectNode out = M.createObjectNode();
            List<String> keys = new ArrayList<>();
            n.fieldNames().forEachRemaining(keys::add);
            Collections.sort(keys);
            keys.forEach(k -> out.set(k, sort(n.get(k))));
            return out;
        }
        if (n.isArray()) {
            ArrayNode out = M.createArrayNode();
            n.forEach(x -> out.add(sort(x)));
            return out;
        }
        return n;
    }
}