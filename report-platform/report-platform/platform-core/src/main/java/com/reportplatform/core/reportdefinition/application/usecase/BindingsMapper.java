package com.reportplatform.core.reportdefinition.application.usecase;

import com.reportplatform.core.reportdefinition.application.command.ParameterBindingInput;
import com.reportplatform.core.reportdefinition.application.port.out.TemplateSnapshotPort.JrxmlParam;
import com.reportplatform.core.reportdefinition.domain.exception.DuplicateBindingParameterException;
import com.reportplatform.core.reportdefinition.domain.exception.EmptySchemaException;
import com.reportplatform.core.reportdefinition.domain.exception.InvalidBindingParameterNameException;
import com.reportplatform.core.reportdefinition.domain.exception.InvalidDeclaredTypeException;
import com.reportplatform.core.reportdefinition.domain.exception.MissingDeclaredTypeException;
import com.reportplatform.core.reportdefinition.domain.exception.MissingRequiredParameterException;
import com.reportplatform.core.reportdefinition.domain.exception.ParameterTypeMismatchException;
import com.reportplatform.core.reportdefinition.domain.exception.UnknownJrxmlParameterException;
import com.reportplatform.core.reportdefinition.domain.model.ParameterBinding;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

final class BindingsMapper {
    private BindingsMapper() {}

    private static final Pattern PARAM_NAME = Pattern.compile("^[A-Za-z_][A-Za-z0-9_]*$");
    private static final Set<String> ALLOWED_TYPES =
            Set.of("STRING", "INTEGER", "DECIMAL", "DATE", "DATETIME", "BOOLEAN");
    private static final List<String> ALLOWED_TYPES_LIST =
            List.of("STRING", "INTEGER", "DECIMAL", "DATE", "DATETIME", "BOOLEAN");

    /** Từ REST input -> binding CHƯA deprecated (deprecation chỉ qua hành động riêng US-012 S3). */
    static List<ParameterBinding> toDomain(List<ParameterBindingInput> inputs) {
        return inputs == null ? List.of() : inputs.stream()
                .map(i -> ParameterBinding.active(i.jrxmlParamName(), i.jsonPath(), i.required(),
                        i.declaredType()))
                .toList();
    }

    /** US-042 + US-010 cross-check (giữ nguyên logic Lượt 6/8). */
    static List<String> crossCheck(List<ParameterBinding> bindings, List<JrxmlParam> jrxmlParams,
                                   boolean strict) {
        List<ParameterBinding> bs = bindings == null ? List.of() : bindings;
        List<JrxmlParam> ps = jrxmlParams == null ? List.of() : jrxmlParams;

        Set<String> seen = new HashSet<>();
        for (ParameterBinding b : bs) {
            if (!PARAM_NAME.matcher(b.jrxmlParamName()).matches()) {
                throw new InvalidBindingParameterNameException(b.jrxmlParamName());
            }
            if (b.declaredType() == null || b.declaredType().isBlank()) {
                throw new MissingDeclaredTypeException(b.jrxmlParamName());
            }
            if (!ALLOWED_TYPES.contains(b.declaredType().toUpperCase())) {
                throw new InvalidDeclaredTypeException(
                        b.jrxmlParamName(), b.declaredType(), ALLOWED_TYPES_LIST);
            }
            if (!seen.add(b.jrxmlParamName())) {
                throw new DuplicateBindingParameterException(b.jrxmlParamName());
            }
        }
        if (bs.isEmpty() && !ps.isEmpty()) {
            throw new EmptySchemaException();
        }
        Map<String, JrxmlParam> byName = ps.stream()
                .collect(Collectors.toMap(JrxmlParam::name, Function.identity(), (a, x) -> a));
        List<String> knownNames = ps.stream().map(JrxmlParam::name).toList();
        List<String> extraWarnings = new ArrayList<>();
        for (ParameterBinding b : bs) {
            JrxmlParam p = byName.get(b.jrxmlParamName());
            if (p == null) {
                if (strict) throw new UnknownJrxmlParameterException(b.jrxmlParamName(), knownNames);
                extraWarnings.add(b.jrxmlParamName());
                continue;
            }
            if (p.type() != null
                    && !"UNKNOWN".equalsIgnoreCase(p.type())
                    && !b.declaredType().equalsIgnoreCase(p.type())) {
                throw new ParameterTypeMismatchException(b.jrxmlParamName(), p.type(), b.declaredType());
            }
        }
        Set<String> boundNames = bs.stream().map(ParameterBinding::jrxmlParamName)
                .collect(Collectors.toSet());
        List<String> missing = new ArrayList<>();
        for (JrxmlParam p : ps) {
            if (p.required() && !boundNames.contains(p.name())) missing.add(p.name());
        }
        if (!missing.isEmpty()) throw new MissingRequiredParameterException(missing);
        return extraWarnings;
    }
}
