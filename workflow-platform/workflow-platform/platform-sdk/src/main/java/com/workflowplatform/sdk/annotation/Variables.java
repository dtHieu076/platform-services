package com.workflowplatform.sdk.annotation;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

@Retention(RetentionPolicy.RUNTIME)
@Target(ElementType.PARAMETER)
public @interface Variables {

  /**
   * Đường dẫn lấy dữ liệu trong map biến của Job. Nếu để trống "" thì lấy toàn bộ map và
   * deserialize vào POJO, còn nếu có giá trị thì chỉ lấy đúng key đó (ví dụ "customer"). Lưu ý là
   * hiện tại chỉ hỗ trợ 1 cấp, nên "customer.address" được hiểu là một key có tên y nguyên như vậy
   * chứ không phải là đường dẫn nhiều cấp.
   */
  String path() default "";

  /**
   * Dữ liệu tại path có bắt buộc phải khác null hay không. Mặc định là true, nghĩa là thiếu dữ liệu
   * sẽ báo lỗi; nếu để false thì khi thiếu dữ liệu sẽ trả về POJO null.
   */
  boolean required() default true;
}
