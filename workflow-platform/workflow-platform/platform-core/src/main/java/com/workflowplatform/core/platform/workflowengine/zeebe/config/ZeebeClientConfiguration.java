package com.workflowplatform.core.platform.workflowengine.zeebe.config;

import io.camunda.zeebe.client.ZeebeClient;
import io.camunda.zeebe.client.ZeebeClientBuilder;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Proxy;
import java.util.concurrent.atomic.AtomicReference;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Slf4j
@Configuration
@ConditionalOnProperty(name = "workflow.engine.type", havingValue = "zeebe", matchIfMissing = true)
public class ZeebeClientConfiguration {

  private final String gatewayAddress;
  private final boolean plaintext;

  public ZeebeClientConfiguration(
      @Value("${platform.zeebe.grpc-address:localhost:26500}") String gatewayAddress,
      @Value("${platform.zeebe.plaintext:true}") boolean plaintext) {
    this.gatewayAddress = gatewayAddress;
    this.plaintext = plaintext;
  }

  /**
   * Holder giữ ZeebeClient hiện tại, cho phép reset channel runtime khi phát hiện stuck.
   *
   * <p>Đây là nguồn duy nhất tạo ZeebeClient — không có bean ZeebeClient "thật" nào khác. Bean
   * {@link #zeebeClient(ZeebeClientHolder)} bên dưới là một dynamic proxy luôn delegate về
   * holder.current() ở mỗi lần gọi method.
   */
  @Bean
  ZeebeClientHolder zeebeClientHolder() {
    ZeebeClientHolder holder = new ZeebeClientHolder(gatewayAddress, plaintext);
    log.info("zeebe_client_holder_created gateway={} plaintext={}", gatewayAddress, plaintext);
    return holder;
  }

  /**
   * Dynamic proxy implements {@link ZeebeClient}, luôn delegate mọi method call về {@code
   * holder.current()}.
   *
   * <p>Nhờ vậy, tất cả bean/adapter hiện tại inject {@code ZeebeClient} vẫn chạy đúng, nhưng lần
   * gọi sau khi {@code holder.recreate()} sẽ tự động dùng channel mới — không cần sửa gì ở các
   * adapter khác (deployment, message, variable, instance).
   */
  @Bean
  ZeebeClient zeebeClient(ZeebeClientHolder holder) {
    return (ZeebeClient)
        Proxy.newProxyInstance(
            ZeebeClient.class.getClassLoader(),
            new Class<?>[] {ZeebeClient.class},
            (proxy, method, args) -> {
              // Các method của Object (equals/hashCode/toString) cần xử lý đặc biệt để
              // tránh Spring nhầm lẫn khi đăng ký bean.
              if (method.getDeclaringClass() == Object.class) {
                switch (method.getName()) {
                  case "equals":
                    return proxy == args[0];
                  case "hashCode":
                    return System.identityHashCode(proxy);
                  case "toString":
                    return "DelegatingZeebeClient[holder=" + holder + "]";
                  default:
                    // fall-through: delegate xuống client thật
                }
              }

              try {
                return method.invoke(holder.current(), args);
              } catch (InvocationTargetException e) {
                // Unwrap để exception gốc lộ ra đúng kiểu — Camunda client throw các
                // ZeebeClientException, không bọc trong InvocationTargetException.
                Throwable cause = e.getCause();
                if (cause instanceof RuntimeException re) {
                  throw re;
                }
                if (cause instanceof Error err) {
                  throw err;
                }
                throw new IllegalStateException(
                    "Unexpected checked exception from ZeebeClient." + method.getName(), cause);
              }
            });
  }

  @Bean
  ApplicationRunner zeebeWarmup(ZeebeClientHolder holder) {
    return args -> {
      long startedAtNanos = System.nanoTime();
      try {
        var topology = holder.current().newTopologyRequest().send().join();
        int totalPartitions =
            topology.getBrokers().stream().mapToInt(b -> b.getPartitions().size()).sum();
        long elapsedMs = (System.nanoTime() - startedAtNanos) / 1_000_000L;
        log.info(
            "zeebe_channel_warmed_up brokers={} partitions={} elapsedMs={}",
            topology.getBrokers().size(),
            totalPartitions,
            elapsedMs);
      } catch (RuntimeException e) {
        log.warn(
            "zeebe_warmup_failed elapsedMs={} errorType={} errorMessage={}",
            (System.nanoTime() - startedAtNanos) / 1_000_000L,
            e.getClass().getName(),
            e.getMessage());
      }
    };
  }

  /**
   * Wrapper cho ZeebeClient với method {@link #recreate()} để force đóng channel cũ và mở channel
   * mới khi phát hiện connection stuck.
   */
  public static final class ZeebeClientHolder {

    private final String gatewayAddress;
    private final boolean plaintext;
    private final AtomicReference<ZeebeClient> current;

    ZeebeClientHolder(String gatewayAddress, boolean plaintext) {
      this.gatewayAddress = gatewayAddress;
      this.plaintext = plaintext;
      this.current = new AtomicReference<>(build());
    }

    public ZeebeClient current() {
      return current.get();
    }

    /**
     * Force đóng channel cũ, build channel mới. Dùng khi ActivateJobs fail liên tiếp với
     * connection-level error (DEADLINE_EXCEEDED / UNAVAILABLE / RST_STREAM).
     *
     * <p>Thread-safe: nhiều thread cùng gọi sẽ chỉ tạo 1 channel mới, các thread khác sẽ nhận
     * channel đã được tạo bởi thread đầu tiên. Channel cũ được close bởi thread thắng cuộc.
     */
    public void recreate() {
      ZeebeClient old = current.getAndUpdate(client -> build());
      if (old != null) {
        try {
          old.close();
          log.warn("zeebe_channel_recreated old_channel_closed");
        } catch (RuntimeException e) {
          log.warn("zeebe_old_channel_close_failed error={}", e.getMessage());
        }
      }
    }

    private ZeebeClient build() {
      ZeebeClientBuilder builder =
          ZeebeClient.newClientBuilder()
              .gatewayAddress(gatewayAddress)
              .maxMessageSize(64 * 1024 * 1024);
      if (plaintext) {
        builder = builder.usePlaintext();
      }
      return builder.build();
    }
  }
}
