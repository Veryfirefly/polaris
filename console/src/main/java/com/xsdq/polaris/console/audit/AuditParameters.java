package com.xsdq.polaris.console.audit;

import com.fasterxml.jackson.databind.*;
import com.fasterxml.jackson.databind.node.*;
import com.xsdq.polaris.application.audit.capture.AuditFacts.Change;
import jakarta.servlet.http.HttpServletRequest;
import java.util.*;
import java.util.regex.Pattern;
import org.springframework.stereotype.Component;
import org.springframework.web.multipart.MultipartHttpServletRequest;
import org.springframework.web.servlet.HandlerMapping;

@Component
final class AuditParameters {
  private static final Pattern SECRET = Pattern.compile(
      "password|passwd|pwd|credential|secret|token|cookie|authorization|signature|privatekey|apikey|sessionid|验证码|密码|captcha|otp");
  private static final Pattern PERSONAL = Pattern.compile(
      "phone|mobile|contact|email|address|idcard|identity|bankcard|身份证|手机号");
  private final ObjectMapper json;

  AuditParameters(ObjectMapper json) { this.json = json; }

  static String clean(String value, int max) {
    if (value == null) return null;
    int end = Math.min(value.length(), max);
    if (end > 0 && Character.isHighSurrogate(value.charAt(end - 1))) end--;
    return value.substring(0, end).replaceAll("[\\p{Cntrl}\\p{Cf}]", " ").trim();
  }

  String request(HttpServletRequest request, AuditOperation policy) {
    if (policy == null) return null;
    try {
      var data = json.createObjectNode();
      Object variables = request.getAttribute(HandlerMapping.URI_TEMPLATE_VARIABLES_ATTRIBUTE);
      if (variables != null) data.set("path", json.valueToTree(variables));
      if (!request.getParameterMap().isEmpty()) data.set("query", json.valueToTree(request.getParameterMap()));
      Object body = request.getAttribute(AuditOperation.class.getName());
      if (body != null) data.set("body", json.valueToTree(body));
      if (request instanceof MultipartHttpServletRequest multi) {
        data.set("files", json.valueToTree(multi.getFileMap().values().stream().limit(16)
            .map(file -> Map.of("field", file.getName(), "size", file.getSize())).toList()));
      }
      return bounded(redact(data, policy, 0));
    } catch (RuntimeException ex) {
      return "{\"omitted\":true}";
    }
  }

  String changes(List<Change> changes, AuditOperation policy) {
    if (changes.isEmpty() || policy == null) return null;
    var entries = json.createArrayNode();
    for (Change change : changes) {
      String key = change.field();
      if (hidden(key, policy)) continue;
      ObjectNode item = entries.addObject().put("field", key);
      item.set("before", value(key, json.valueToTree(change.before()), policy, 0));
      item.set("after", value(key, json.valueToTree(change.after()), policy, 0));
    }
    return bounded(entries);
  }

  private JsonNode redact(JsonNode node, AuditOperation policy, int depth) {
    if (depth > 6) return TextNode.valueOf("…");
    if (node.isObject()) {
      var safe = json.createObjectNode();
      node.properties().stream().limit(64).forEach(entry -> {
        String name = entry.getKey();
        if (!hidden(name, policy)) {
          safe.set(clean(name, 64), value(name, entry.getValue(), policy, depth + 1));
        }
      });
      return safe;
    }
    if (node.isArray()) {
      var safe = json.createArrayNode();
      for (int i = 0; i < Math.min(node.size(), 100); i++) safe.add(redact(node.get(i), policy, depth + 1));
      if (node.size() > 100) safe.add("…");
      return safe;
    }
    return node.isTextual() ? TextNode.valueOf(clean(node.asText(), 256)) : node;
  }

  private boolean hidden(String key, AuditOperation policy) {
    return SECRET.matcher(normalize(key)).find() || matches(policy.ignore(), key);
  }

  private JsonNode value(String key, JsonNode node, AuditOperation policy, int depth) {
    if (node.isNull()) return node;
    if (matches(policy.mask(), key) || (!matches(policy.keep(), key) && PERSONAL.matcher(normalize(key)).find())) {
      return TextNode.valueOf("***");
    }
    if (node.isTextual() && matches(new String[]{"path", "url", "redirect"}, key)) {
      String path = node.asText().split("[?#]", 2)[0].replaceFirst("://[^/]*@", "://***@");
      return TextNode.valueOf(clean(path, 256));
    }
    return redact(node, policy, depth);
  }

  private static boolean matches(String[] names, String key) {
    return Arrays.stream(names).anyMatch(key::equalsIgnoreCase);
  }

  private static String normalize(String key) {
    return key.toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9\\p{IsHan}]", "");
  }

  private static String bounded(JsonNode node) {
    String text = node.toString();
    return text.length() <= 8192 ? text : "{\"truncated\":true}";
  }
}
