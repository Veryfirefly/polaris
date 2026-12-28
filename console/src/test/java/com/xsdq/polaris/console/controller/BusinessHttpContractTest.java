package com.xsdq.polaris.console.controller;

import static org.junit.Assert.*;

import com.xsdq.polaris.console.audit.AuditOperation;

import org.junit.Test;
import org.springframework.context.annotation.ClassPathScanningCandidateComponentProvider;
import org.springframework.core.annotation.AnnotatedElementUtils;
import org.springframework.core.type.filter.AnnotationTypeFilter;
import org.springframework.web.bind.annotation.*;

import java.lang.reflect.Method;
import java.lang.reflect.Parameter;
import java.lang.reflect.Type;
import java.nio.charset.StandardCharsets;
import java.util.*;
import java.util.List;
import java.util.stream.Collectors;

/** 对比拆分前的公开协议，Controller 类名、方法名及 Bean 名称不属于 HTTP 契约。 */
public class BusinessHttpContractTest {
    @Test
    public void mappingsKeepArgumentsResultsAndAuditSettings() throws Exception {
        var scanner = new ClassPathScanningCandidateComponentProvider(false);
        scanner.addIncludeFilter(new AnnotationTypeFilter(RestController.class));
        var actual = new ArrayList<String>();
        for (String area : List.of("product", "inventory", "procurement")) {
            var pkg = "com.xsdq.polaris.console.controller." + area;
            for (var bean : scanner.findCandidateComponents(pkg)) {
                var type = Class.forName(bean.getBeanClassName());
                var root = type.getAnnotation(RequestMapping.class).value()[0];
                for (var method : type.getDeclaredMethods()) {
                    var mapping =
                            AnnotatedElementUtils.findMergedAnnotation(
                                    method, RequestMapping.class);
                    if (mapping == null) continue;
                    String params =
                            Arrays.stream(method.getParameters())
                                    .map(this::parameter)
                                    .collect(Collectors.joining(","));
                    var paths = mapping.path().length == 0 ? new String[] {""} : mapping.path();
                    for (var path : paths)
                        for (var verb : mapping.method())
                            actual.add(
                                    String.join(
                                            " ",
                                            verb.name(),
                                            root + path,
                                            params.isEmpty() ? "-" : params,
                                            typeName(method.getGenericReturnType()),
                                            audit(method)));
                }
            }
        }
        try (var input = getClass().getResourceAsStream("/verification/business-http.txt")) {
            assertNotNull(input);
            var expected =
                    new String(input.readAllBytes(), StandardCharsets.UTF_8)
                            .lines()
                            .sorted()
                            .toList();
            assertEquals(expected, actual.stream().sorted().toList());
        }
    }

    private String parameter(Parameter parameter) {
        String type = typeName(parameter.getParameterizedType());
        var body = parameter.getAnnotation(RequestBody.class);
        if (body != null) {
            assertTrue(body.required());
            return "body:" + type;
        }
        var path = parameter.getAnnotation(PathVariable.class);
        if (path != null) {
            assertTrue(path.required());
            return "path:" + name(path.value(), path.name(), parameter) + ":" + type;
        }
        var query = parameter.getAnnotation(RequestParam.class);
        assertNotNull(parameter.toString(), query);
        boolean hasDefault = !ValueConstants.DEFAULT_NONE.equals(query.defaultValue());
        assertTrue(hasDefault || query.required());
        return "param:"
                + name(query.value(), query.name(), parameter)
                + ":"
                + type
                + (hasDefault ? "=" + query.defaultValue() : "");
    }

    private String name(String value, String alias, Parameter parameter) {
        if (!value.isEmpty()) return value;
        return alias.isEmpty() ? parameter.getName() : alias;
    }

    private String typeName(Type type) {
        return type.getTypeName().replaceAll("(?:[a-z]+\\.)+", "");
    }

    private String audit(Method method) {
        var operation = method.getAnnotation(AuditOperation.class);
        if (operation == null) return "-";
        var fields = new ArrayList<String>();
        for (String field : operation.ignore()) fields.add("ignore=" + field);
        for (String field : operation.mask()) fields.add("mask=" + field);
        for (String field : operation.keep()) fields.add("keep=" + field);
        return fields.isEmpty() ? "audit" : String.join(",", fields);
    }
}
