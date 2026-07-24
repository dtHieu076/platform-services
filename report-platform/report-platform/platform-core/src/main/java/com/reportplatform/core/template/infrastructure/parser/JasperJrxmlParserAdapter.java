package com.reportplatform.core.template.infrastructure.parser;

import com.reportplatform.core.template.application.port.out.JrxmlParserPort;
import com.reportplatform.core.template.domain.exception.InvalidJrxmlException;
import com.reportplatform.core.template.domain.model.ParameterType;
import com.reportplatform.core.template.domain.model.TemplateParameter;

import net.sf.jasperreports.engine.JRParameter;
import net.sf.jasperreports.engine.design.JasperDesign;
import net.sf.jasperreports.engine.xml.JRXmlLoader;

import java.io.ByteArrayInputStream;
import java.util.ArrayList;
import java.util.List;

/**
 * Impl bằng JasperReports API — dùng {@link JRXmlLoader} để load design,
 * lấy list parameter (bỏ qua system parameters mặc định).
 */
public final class JasperJrxmlParserAdapter implements JrxmlParserPort {

    @Override
    public List<TemplateParameter> parseParameters(byte[] jrxmlContent) {
        if (jrxmlContent == null || jrxmlContent.length == 0) {
            throw new InvalidJrxmlException("empty content");
        }
        JasperDesign design;
        try {
            design = JRXmlLoader.load(new ByteArrayInputStream(jrxmlContent));
        } catch (Exception ex) {
            throw new InvalidJrxmlException("cannot parse JRXML: " + ex.getMessage(), ex);
        }

        List<TemplateParameter> result = new ArrayList<>();
        for (JRParameter p : design.getParametersList()) {
            if (p.isSystemDefined()) continue;    // bỏ REPORT_LOCALE, REPORT_TIME_ZONE, ...
            String defaultExpr = p.getDefaultValueExpression() == null
                    ? null : p.getDefaultValueExpression().getText();
            String description = p.getDescription();
            ParameterType type = ParameterType.fromJavaClassName(
                    p.getValueClassName() != null ? p.getValueClassName() : "java.lang.String");
            result.add(new TemplateParameter(
                    p.getName(),
                    type,
                    description,
                    p.isForPrompting(),
                    defaultExpr
            ));
        }
        return result;
    }
}
