package com.reportplatform.core.template.application.port.out;

import com.reportplatform.core.template.domain.model.TemplateParameter;

import java.util.List;

/**
 * Port parse JRXML content → trích xuất list tham số.
 * Adapter impl bằng JasperReports API (JRXmlLoader).
 *
 * <p>Throw {@link com.reportplatform.core.template.domain.exception.InvalidJrxmlException}
 * nếu content không parse được.
 */
public interface JrxmlParserPort {
    List<TemplateParameter> parseParameters(byte[] jrxmlContent);
}
