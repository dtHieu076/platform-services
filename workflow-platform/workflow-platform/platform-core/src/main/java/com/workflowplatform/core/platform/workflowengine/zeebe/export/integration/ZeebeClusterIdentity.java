package com.workflowplatform.core.platform.workflowengine.zeebe.export.integration;

import io.camunda.zeebe.client.ZeebeClient;
import io.camunda.zeebe.client.api.response.Topology;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.Comparator;
import java.util.HexFormat;
import java.util.List;
import java.util.stream.Collectors;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Lazy;
import org.springframework.stereotype.Component;

/**
 * Xác định danh tính cluster Zeebe một cách ổn định qua restart.
 *
 * <p>Ưu tiên:
 *
 * <ol>
 *   <li>{@code ZEEBE_CLUSTER_ID} config — nếu user set cứng.
 *   <li>Topology cluster id (Zeebe 8.3+).
 *   <li>Hash stable của danh sách broker endpoints — fallback.
 * </ol>
 *
 * <p>Cluster id được dùng làm namespace cho dedup key, đảm bảo:
 *
 * <ul>
 *   <li>Dev restart: cùng cluster → dedup giữ nguyên (đúng semantics replay).
 *   <li>Prod đổi cluster: cluster id khác → dedup fresh (tránh collision).
 * </ul>
 */
@Slf4j
@Component
public class ZeebeClusterIdentity {

  private final String clusterId;

  public ZeebeClusterIdentity(
      @Lazy ZeebeClient client,
      @Value("${platform.zeebe-export.dedup.manual-cluster-id:}") String manualClusterId,
      @Value("${platform.zeebe.grpc-address:localhost:26500}") String grpcAddress) {
    if (manualClusterId != null && !manualClusterId.isBlank()) {
      this.clusterId = manualClusterId.trim();
      log.info("zeebe_cluster_identity source=manual id={}", clusterId);
      return;
    }
    String resolved = tryTopology(client);
    if (resolved == null) {
      resolved = hashFromAddress(grpcAddress);
      log.info(
          "zeebe_cluster_identity source=address-hash address={} id={}", grpcAddress, resolved);
    } else {
      log.info("zeebe_cluster_identity source=topology id={}", resolved);
    }
    this.clusterId = resolved;
  }

  public String clusterId() {
    return clusterId;
  }

  private String tryTopology(ZeebeClient client) {
    try {
      Topology topology = client.newTopologyRequest().send().join();
      // Zeebe 8.3+: getClusterId; older: không có → fallback hash brokers
      try {
        var method = topology.getClass().getMethod("getClusterId");
        Object v = method.invoke(topology);
        if (v != null) {
          String s = v.toString().trim();
          if (!s.isEmpty()) return s;
        }
      } catch (ReflectiveOperationException ignored) {
        // fallback
      }
      // Hash stable của brokers
      List<String> endpoints =
          topology.getBrokers().stream()
              .map(b -> b.getHost() + ":" + b.getPort())
              .sorted(Comparator.naturalOrder())
              .collect(Collectors.toList());
      return sha256(String.join(",", endpoints));
    } catch (RuntimeException e) {
      log.warn("zeebe_cluster_identity_topology_failed error={}", e.getMessage());
      return null;
    }
  }

  private String hashFromAddress(String address) {
    return sha256(address == null ? "unknown" : address);
  }

  private static String sha256(String input) {
    try {
      MessageDigest md = MessageDigest.getInstance("SHA-256");
      byte[] digest = md.digest(input.getBytes(StandardCharsets.UTF_8));
      return HexFormat.of().formatHex(digest).substring(0, 16); // 64-bit hex
    } catch (Exception e) {
      return String.valueOf(input.hashCode() & 0xFFFFFFFFL);
    }
  }
}
