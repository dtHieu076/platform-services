package com.workflowplatform.core.selfhealing.domain.bpmn.vo;

import java.util.List;
import java.util.Map;
import java.util.Objects;

public record BpmnPatchOperation(Type type, String targetElementId, Map<String, Object> params) {

  public BpmnPatchOperation {
    Objects.requireNonNull(type, "type");
    Objects.requireNonNull(targetElementId, "targetElementId");
    params = params == null ? Map.of() : Map.copyOf(params);
  }

  public enum Type {
    SET_ATTRIBUTE,
    INSERT_CHILD,
    SET_ATTRIBUTE_ON_CHILD
  }

  public record WrapperSpec(String namespace, String localName) {
    public WrapperSpec {
      Objects.requireNonNull(namespace, "namespace");
      Objects.requireNonNull(localName, "localName");
    }
  }

  public static BpmnPatchOperation setAttribute(String elementId, String attr, String value) {
    return new BpmnPatchOperation(
        Type.SET_ATTRIBUTE, elementId, Map.of("attribute", attr, "value", value));
  }

  public static BpmnPatchOperation insertChildWrapped(
      String parentId,
      List<WrapperSpec> wrappers,
      String childNamespace,
      String childLocalName,
      Map<String, String> childAttributes,
      String childTextContent) {
    return new BpmnPatchOperation(
        Type.INSERT_CHILD,
        parentId,
        Map.of(
            "wrappers", wrappers == null ? List.of() : List.copyOf(wrappers),
            "namespace", childNamespace,
            "localName", childLocalName,
            "attributes", childAttributes == null ? Map.of() : Map.copyOf(childAttributes),
            "textContent", childTextContent == null ? "" : childTextContent));
  }

  public static BpmnPatchOperation setAttributeOnChild(
      String parentId, List<WrapperSpec> childPath, String attr, String value) {
    return new BpmnPatchOperation(
        Type.SET_ATTRIBUTE_ON_CHILD,
        parentId,
        Map.of(
            "childPath", childPath == null ? List.of() : List.copyOf(childPath),
            "attribute", attr,
            "value", value));
  }

  public String describe() {
    return switch (type) {
      case SET_ATTRIBUTE ->
          "SET_ATTRIBUTE "
              + params.get("attribute")
              + "=\""
              + params.get("value")
              + "\" on "
              + targetElementId;
      case INSERT_CHILD -> "INSERT_CHILD " + params.get("localName") + " into " + targetElementId;
      case SET_ATTRIBUTE_ON_CHILD ->
          "SET_ATTRIBUTE_ON_CHILD "
              + params.get("attribute")
              + "=\""
              + params.get("value")
              + "\" on descendant of "
              + targetElementId;
    };
  }
}
