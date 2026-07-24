package com.workflowplatform.core.infrastructure.bpmn;

import com.workflowplatform.core.common.exception.BusinessException;
import com.workflowplatform.core.common.exception.ErrorCode;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.w3c.dom.Document;
import org.w3c.dom.Element;
import org.w3c.dom.Node;
import org.w3c.dom.NodeList;
import javax.xml.parsers.DocumentBuilderFactory;
import java.io.ByteArrayInputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;

@Slf4j
@Service
public class BpmnParserService {

    // Danh sách whitelist các loại phần tử (BPMN Node types) hợp lệ để nhận Token
    private static final Set<String> WHITELIST_ELEMENTS = Set.of(
            "serviceTask", "userTask", "sendTask", "receiveTask", "scriptTask",
            "businessRuleTask", "manualTask", "subProcess", "callActivity",
            "exclusiveGateway", "parallelGateway", "inclusiveGateway", "eventBasedGateway",
            "startEvent", "endEvent", "intermediateCatchEvent", "intermediateThrowEvent", "boundaryEvent");

    /**
     * Phân tích tệp BPMN XML thô và trả về danh sách các phần tử đích hợp lệ.
     */
    public List<BpmnTargetElement> parseTargetElements(String bpmnXml) {
        if (bpmnXml == null || bpmnXml.isBlank()) {
            throw BusinessException.of(ErrorCode.BPMN_INVALID_SYNTAX, "Nội dung BPMN XML trống");
        }

        List<BpmnTargetElement> targetElements = new ArrayList<>();
        try {
            DocumentBuilderFactory factory = DocumentBuilderFactory.newInstance();
            factory.setNamespaceAware(true);
            // Ngăn chặn tấn công XML External Entity (XXE)
            factory.setFeature("http://apache.org/xml/features/disallow-doctype-decl", true);

            var builder = factory.newDocumentBuilder();
            Document document = builder.parse(new ByteArrayInputStream(bpmnXml.getBytes(StandardCharsets.UTF_8)));
            document.getDocumentElement().normalize();

            // Duyệt qua tất cả các Node trong tài liệu XML
            NodeList nodeList = document.getElementsByTagName("*");
            for (int i = 0; i < nodeList.getLength(); i++) {
                Node node = nodeList.item(i);
                if (node.getNodeType() == Node.ELEMENT_NODE) {
                    Element element = (Element) node;
                    String localName = element.getLocalName();

                    // Nếu thuộc lớp phần tử cần bóc tách
                    if (localName != null && WHITELIST_ELEMENTS.contains(localName)) {
                        String id = element.getAttribute("id");
                        if (id != null && !id.isBlank()) {
                            String name = element.getAttribute("name");
                            targetElements.add(BpmnTargetElement.builder()
                                    .elementId(id)
                                    .elementName(name != null && !name.isBlank() ? name : id)
                                    .elementType(toCapitalSnakeCase(localName))
                                    .build());
                        }
                    }
                }
            }
        } catch (Exception e) {
            log.error("Lỗi phân tích cú pháp BPMN XML", e);
            throw BusinessException.of(ErrorCode.BPMN_INVALID_SYNTAX,
                    "Cấu trúc XML của quy trình không hợp lệ: " + e.getMessage());
        }

        return targetElements;
    }

    private String toCapitalSnakeCase(String camelCase) {
        if (camelCase == null || camelCase.isEmpty()) {
            return "";
        }
        return camelCase.replaceAll("(?<!_)(?=[A-Z])", "_").toUpperCase();
    }
}