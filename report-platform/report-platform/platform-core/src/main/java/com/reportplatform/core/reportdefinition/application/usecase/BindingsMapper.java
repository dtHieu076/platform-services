package com.reportplatform.core.reportdefinition.application.usecase;

import com.reportplatform.core.reportdefinition.application.command.ParameterBindingInput;
import com.reportplatform.core.reportdefinition.domain.model.ParameterBinding;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

import com.reportplatform.core.reportdefinition.domain.exception.UnknownJrxmlParameterException;

final class BindingsMapper {
    private BindingsMapper() {}

    static List<ParameterBinding> toDomain(List<ParameterBindingInput> inputs) {
        return inputs == null ? List.of() : inputs.stream()
                .map(i -> new ParameterBinding(i.jrxmlParamName(), i.jsonPath(), i.required()))
                .toList();
    }

    /**
     * Validate: mọi jrxmlParamName trong bindings phải tồn tại trong list param của JRXML.
     * Chỉ log warning nếu JRXML param không có binding (không throw — cho phép default value).
     */
    static void validateAgainstJrxml(List<ParameterBinding> bindings, List<String> jrxmlParamNames) {
        Set<String> known = new HashSet<>(jrxmlParamNames);
        for (ParameterBinding b : bindings) {
            if (!known.contains(b.jrxmlParamName())) {
                throw new UnknownJrxmlParameterException(b.jrxmlParamName(), jrxmlParamNames);
            }
        }
    }
}
