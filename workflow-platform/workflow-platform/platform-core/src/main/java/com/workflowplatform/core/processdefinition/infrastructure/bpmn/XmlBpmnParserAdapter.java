package com.workflowplatform.core.processdefinition.infrastructure.bpmn;

import com.workflowplatform.core.processdefinition.application.port.out.BpmnParserPort;
import com.workflowplatform.core.shared.application.error.BusinessException;
import com.workflowplatform.core.shared.application.error.ErrorCode;
import org.w3c.dom.Document;
import org.w3c.dom.Element;
import org.w3c.dom.NodeList;
import org.xml.sax.InputSource;

import javax.xml.XMLConstants;
import javax.xml.parsers.DocumentBuilder;
import javax.xml.parsers.DocumentBuilderFactory;
import java.io.StringReader;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.Set;

/**
 * Adapter phân tích tệp BPMN 2.0 XML bằng chuẩn DOM an toàn (chống XXE).
 * Trích xuất Process ID, Process Name và danh sách Topics từ Service Task.
 */
public final class XmlBpmnParserAdapter implements BpmnParserPort {

    @Override
    public ParsedBpmn parse(String bpmnContent) {
        try {
            Document doc = createSafeDocument(bpmnContent);
            
            // Tìm thẻ <process>
            NodeList processNodes = doc.getElementsByTagNameNS("*", "process");
            if (processNodes.getLength() == 0) {
                processNodes = doc.getElementsByTagName("process");
            }
            if (processNodes.getLength() == 0) {
                throw BusinessException.of(ErrorCode.BPMN_INVALID_SYNTAX, "Không tìm thấy phần tử <process> trong tệp BPMN");
            }

            Element processElement = (Element) processNodes.item(0);
            String processId = processElement.getAttribute("id");
            String processName = processElement.getAttribute("name");
            if (processName == null || processName.isBlank()) {
                processName = processId;
            }

            // Trích xuất topics từ tất cả thẻ <serviceTask> -> <zeebe:taskDefinition type="...">
            Set<String> topics = new LinkedHashSet<>();
            NodeList taskDefinitionNodes = doc.getElementsByTagNameNS("*", "taskDefinition");
            for (int i = 0; i < taskDefinitionNodes.getLength(); i++) {
                Element taskDef = (Element) taskDefinitionNodes.item(i);
                String type = taskDef.getAttribute("type");
                if (type != null && !type.isBlank()) {
                    topics.add(type.trim());
                }
            }

            return new ParsedBpmn(processId, processName, new ArrayList<>(topics));
        } catch (BusinessException be) {
            throw be;
        } catch (Exception ex) {
            throw BusinessException.of(ErrorCode.BPMN_INVALID_SYNTAX, "Lỗi phân tích cú pháp BPMN XML: " + ex.getMessage());
        }
    }

    static Document createSafeDocument(String xml) throws Exception {
        DocumentBuilderFactory dbf = DocumentBuilderFactory.newInstance();
        dbf.setNamespaceAware(true);
        // Bảo mật chống lỗ hổng XXE
        dbf.setFeature(XMLConstants.FEATURE_SECURE_PROCESSING, true);
        dbf.setFeature("http://apache.org/xml/features/disallow-doctype-decl", true);
        DocumentBuilder db = dbf.newDocumentBuilder();
        return db.parse(new InputSource(new StringReader(xml)));
    }
}