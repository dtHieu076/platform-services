package com.reportplatform.core.template.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class TemplateParameterDto {
    private String name;
    private String type; // Lớp đối tượng Java gốc (ví dụ: java.lang.String)
    private String jsonType; // Kiểu JSON tương ứng để validate (ví dụ: string)
    private String description; // Mô tả trích xuất từ JRXML
}