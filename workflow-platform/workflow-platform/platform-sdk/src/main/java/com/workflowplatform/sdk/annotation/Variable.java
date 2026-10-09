package com.workflowplatform.sdk.annotation;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

@Retention(RetentionPolicy.RUNTIME)
@Target(ElementType.PARAMETER)
public @interface Variable {

  /** Tên biến cần lấy trong Job. Bắt buộc phải điền. */
  String value();

  /**
   * Biến này có bắt buộc phải có trong Job không. - true (mặc định): thiếu biến → báo lỗi ngay. -
   * false: thiếu biến → trả về null. Lưu ý: nếu đã set defaultValue thì cờ này bị bỏ qua.
   */
  boolean required() default true;

  /**
   * Giá trị mặc định, viết dưới dạng chuỗi. SDK sẽ tự chuyển chuỗi này sang đúng kiểu của tham số.
   * Để trống "" nghĩa là không có giá trị mặc định.
   */
  String defaultValue() default "";
}
