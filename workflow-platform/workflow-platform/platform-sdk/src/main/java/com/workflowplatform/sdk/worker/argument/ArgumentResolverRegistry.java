package com.workflowplatform.sdk.worker.argument;

import com.workflowplatform.sdk.api.transport.VariableConverter;
import java.lang.reflect.Parameter;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * Chain các resolver. defaultRegistry(converter) dựng chain theo thứ tự: VariableResolver →
 * VariablesResolver → JobObjectResolver. Thứ tự quan trọng (annotation-based trước, type-based
 * sau).
 */
public final class ArgumentResolverRegistry {

  private final List<ArgumentResolver> resolvers;

  private ArgumentResolverRegistry(List<ArgumentResolver> resolvers) {
    this.resolvers = List.copyOf(resolvers);
  }

  // --- Factory ---

  /** Chain mặc định gắn với converter cho trước. */
  public static ArgumentResolverRegistry defaultRegistry(VariableConverter converter) {
    Objects.requireNonNull(converter, "converter must not be null");
    List<ArgumentResolver> chain = new ArrayList<>();
    chain.add(new VariableResolver(converter));
    chain.add(new VariablesResolver(converter));
    chain.add(new JobObjectResolver());
    chain.add(new JobContextResolver());
    return new ArgumentResolverRegistry(chain);
  }

  /**
   * Registry với danh sách resolver cho trước, theo thứ tự ưu tiên. Dùng cho test và các trường hợp
   * muốn inject resolver tùy biến.
   */
  public static ArgumentResolverRegistry of(List<ArgumentResolver> resolvers) {
    Objects.requireNonNull(resolvers, "resolvers must not be null");
    return new ArgumentResolverRegistry(resolvers);
  }

  // --- Tra cứu ---

  /**
   * Trả resolver đầu tiên support parameter, hoặc null nếu không có. Null ở bước đăng ký nghĩa là
   * lỗi signature, caller nên báo lỗi rõ ràng.
   */
  public ArgumentResolver findResolver(Parameter parameter) {
    for (ArgumentResolver resolver : resolvers) {
      if (resolver.supports(parameter)) {
        return resolver;
      }
    }
    return null;
  }

  public List<ArgumentResolver> getResolvers() {
    return resolvers;
  }
}
