package com.workflowplatform.sdk.annotation;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

@Retention(RetentionPolicy.RUNTIME)
@Target(ElementType.PARAMETER)
public @interface Variable {

  /** Tên khóa (key) của biến trong Job (Bắt buộc). */
  String value();

  /**
   * Quy định biến có bắt buộc phải tồn tại trong Job hay không. Mặc định là true. Bị bỏ qua nếu
   * defaultValue được thiết lập.
   */
  boolean required() default true;

  /**
   * Giá trị mặc định dạng chuỗi (sẽ tự động ép kiểu sang kiểu dữ liệu của tham số). Chuỗi rỗng ""
   * nghĩa là không có giá trị mặc định.
   */
  String defaultValue() default "";
}
