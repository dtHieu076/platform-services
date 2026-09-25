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
import java.util.List;

/**
 * Adapter phân tích BPMN 2.0 XML bằng DOM an toàn.
 *
 * Trích xuất:
 * - BPMN Process ID.
 * - BPMN Process Name.
 * - Danh sách Service Task.
 * - Topic của từng Service Task từ zeebe:taskDefinition type.
 */
public final class XmlBpmnParserAdapter
        implements BpmnParserPort {

    @Override
    public ParsedBpmn parse(String bpmnContent) {
        try {
            Document document =
                    createSafeDocument(bpmnContent);

            Element processElement =
                    findProcessElement(document);

            String processId =
                    normalizeRequiredAttribute(
                            processElement,
                            "id",
                            "Phần tử <process> thiếu thuộc tính id"
                    );

            String processName =
                    normalizeOptionalAttribute(
                            processElement,
                            "name"
                    );

            if (processName == null) {
                processName = processId;
            }

            List<ParsedServiceTask> serviceTasks =
                    parseServiceTasks(document);

            return new ParsedBpmn(
                    processId,
                    processName,
                    serviceTasks
            );
        } catch (BusinessException exception) {
            throw exception;
        } catch (Exception exception) {
            throw BusinessException.of(
                    ErrorCode.BPMN_INVALID_SYNTAX,
                    "Lỗi phân tích cú pháp BPMN XML: "
                            + exception.getMessage()
            );
        }
    }

    /**
     * Tìm phần tử BPMN process đầu tiên.
     */
    private Element findProcessElement(
            Document document
    ) {
        NodeList processNodes =
                document.getElementsByTagNameNS(
                        "*",
                        "process"
                );

        if (processNodes.getLength() == 0) {
            processNodes =
                    document.getElementsByTagName(
                            "process"
                    );
        }

        if (processNodes.getLength() == 0) {
            throw BusinessException.of(
                    ErrorCode.BPMN_INVALID_SYNTAX,
                    "Không tìm thấy phần tử <process> "
                            + "trong tệp BPMN"
            );
        }

        return (Element) processNodes.item(0);
    }

    /**
     * Parse từng Service Task và Topic tương ứng.
     *
     * Không khử trùng Service Task vì nhiều Service Task
     * có thể sử dụng cùng một Topic. Việc tạo danh sách
     * Topic duy nhất được thực hiện bởi
     * ParsedBpmn.referencedTopics().
     */
    private List<ParsedServiceTask> parseServiceTasks(
            Document document
    ) {
        NodeList serviceTaskNodes =
                document.getElementsByTagNameNS(
                        "*",
                        "serviceTask"
                );

        if (serviceTaskNodes.getLength() == 0) {
            serviceTaskNodes =
                    document.getElementsByTagName(
                            "serviceTask"
                    );
        }

        List<ParsedServiceTask> serviceTasks =
                new ArrayList<>();

        for (
                int index = 0;
                index < serviceTaskNodes.getLength();
                index++
        ) {
            Element serviceTaskElement =
                    (Element) serviceTaskNodes.item(index);

            String elementId =
                    normalizeRequiredAttribute(
                            serviceTaskElement,
                            "id",
                            "Service Task thiếu thuộc tính id"
                    );

            String elementName =
                    normalizeOptionalAttribute(
                            serviceTaskElement,
                            "name"
                    );

            String topicName =
                    findTopicName(
                            serviceTaskElement,
                            elementId
                    );

            serviceTasks.add(
                    new ParsedServiceTask(
                            elementId,
                            elementName,
                            topicName
                    )
            );
        }

        return List.copyOf(serviceTasks);
    }

    /**
     * Lấy Topic từ taskDefinition nằm bên trong
     * Service Task hiện tại.
     */
    private String findTopicName(
            Element serviceTaskElement,
            String elementId
    ) {
        NodeList taskDefinitionNodes =
                serviceTaskElement
                        .getElementsByTagNameNS(
                                "*",
                                "taskDefinition"
                        );

        if (taskDefinitionNodes.getLength() == 0) {
            taskDefinitionNodes =
                    serviceTaskElement
                            .getElementsByTagName(
                                    "taskDefinition"
                            );
        }

        for (
                int index = 0;
                index < taskDefinitionNodes.getLength();
                index++
        ) {
            Element taskDefinitionElement =
                    (Element) taskDefinitionNodes.item(
                            index
                    );

            String topicName =
                    normalizeOptionalAttribute(
                            taskDefinitionElement,
                            "type"
                    );

            if (topicName != null) {
                return topicName;
            }
        }

        /*
         * Validator cũng kiểm tra điều kiện này.
         * Parser vẫn bảo vệ invariant để tránh trả về
         * ParsedServiceTask không có Topic khi bị gọi
         * trực tiếp từ một luồng khác.
         */
        throw BusinessException.of(
                ErrorCode.BPMN_INVALID_SYNTAX,
                "Service Task '"
                        + elementId
                        + "' thiếu Job Type (Topic) "
                        + "trong zeebe:taskDefinition"
        );
    }

    private String normalizeRequiredAttribute(
            Element element,
            String attributeName,
            String errorMessage
    ) {
        String value =
                normalizeOptionalAttribute(
                        element,
                        attributeName
                );

        if (value == null) {
            throw BusinessException.of(
                    ErrorCode.BPMN_INVALID_SYNTAX,
                    errorMessage
            );
        }

        return value;
    }

    private String normalizeOptionalAttribute(
            Element element,
            String attributeName
    ) {
        if (!element.hasAttribute(attributeName)) {
            return null;
        }

        String value =
                element.getAttribute(attributeName);

        if (value == null) {
            return null;
        }

        String normalized = value.trim();

        return normalized.isEmpty()
                ? null
                : normalized;
    }

    /**
     * Tạo DOM Document với cấu hình chống XXE.
     *
     * Package-private để XmlBpmnValidatorAdapter có thể
     * tái sử dụng cùng một cơ chế đọc XML an toàn.
     */
    static Document createSafeDocument(
            String xml
    ) throws Exception {
        if (xml == null || xml.isBlank()) {
            throw BusinessException.of(
                    ErrorCode.BPMN_INVALID_SYNTAX,
                    "Nội dung BPMN không được để trống"
            );
        }

        DocumentBuilderFactory factory =
                DocumentBuilderFactory.newInstance();

        factory.setNamespaceAware(true);
        factory.setXIncludeAware(false);
        factory.setExpandEntityReferences(false);

        factory.setFeature(
                XMLConstants.FEATURE_SECURE_PROCESSING,
                true
        );

        factory.setFeature(
                "http://apache.org/xml/features/"
                        + "disallow-doctype-decl",
                true
        );

        factory.setFeature(
                "http://xml.org/sax/features/"
                        + "external-general-entities",
                false
        );

        factory.setFeature(
                "http://xml.org/sax/features/"
                        + "external-parameter-entities",
                false
        );

        factory.setAttribute(
                XMLConstants.ACCESS_EXTERNAL_DTD,
                ""
        );

        factory.setAttribute(
                XMLConstants.ACCESS_EXTERNAL_SCHEMA,
                ""
        );

        DocumentBuilder builder =
                factory.newDocumentBuilder();

        return builder.parse(
                new InputSource(
                        new StringReader(xml)
                )
        );
    }
}