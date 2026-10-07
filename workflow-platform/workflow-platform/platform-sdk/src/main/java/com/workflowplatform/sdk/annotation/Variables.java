package com.workflowplatform.sdk.annotation;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

@Retention(RetentionPolicy.RUNTIME)
@Target(ElementType.PARAMETER)
public @interface Variables {

  /**
   * Đường dẫn khóa (key path) trong map biến. Mặc định "" sẽ deserialize toàn bộ map vào POJO. Lưu
   * ý: Hiện tại chỉ hỗ trợ truy xuất 1 cấp (ví dụ "customer.address" là tên key trực tiếp).
   */
  String path() default "";

  /**
   * Quy định đường dẫn (hoặc root map) có bắt buộc khác null hay không. Mặc định là true. Nếu
   * false, trường hợp thiếu dữ liệu sẽ trả về POJO null.
   */
  boolean required() default true;
}
