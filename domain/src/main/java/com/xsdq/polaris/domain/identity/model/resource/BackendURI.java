package com.xsdq.polaris.domain.identity.model.resource;

import java.util.HashSet;
import java.util.Locale;
import java.util.Set;

/** 接口路径是匹配模板，不能用 java.net.URI 解析其中的路径变量。 */
public record BackendURI(String path, String method) {
  private static final Set<String> METHODS =
      Set.of("GET", "HEAD", "POST", "PUT", "PATCH", "DELETE", "OPTIONS", "TRACE");

  public BackendURI {
    method = method == null ? "" : method.toUpperCase(Locale.ROOT);
    if (!METHODS.contains(method)) throw new IllegalArgumentException("非法的 HTTP 方法");
    if (path == null || !path.startsWith("/") || path.length() > 128)
      throw new IllegalArgumentException("接口路径必须以 / 开头且不超过 128 个字符");
    Set<String> names = new HashSet<>();
    String[] segments = path.substring(1).split("/", -1);
    for (int i = 0; i < segments.length; i++) {
      String part = segments[i];
      if (part.equals("*") || part.equals("**") && i == segments.length - 1) continue;
      if (part.matches("\\{[a-zA-Z_][a-zA-Z_0-9]*}") && names.add(part)) continue;
      if (!part.matches("[a-zA-Z0-9_~.-]+") || part.equals(".") || part.equals(".."))
        throw new IllegalArgumentException("接口路径段无效或变量名重复: " + part);
    }
  }

  public static BackendURI of(String path, String method) {
    return new BackendURI(path, method);
  }

  /** 两个模式是否可能匹配同一请求。仅支持完整路径段变量、单段 * 和末尾 **。 */
  public boolean overlaps(BackendURI other) {
    if (!method.equals(other.method)) return false;
    String[] left = path.split("/");
    String[] right = other.path.split("/");
    int i = 1;
    for (; i < Math.min(left.length, right.length); i++) {
      if ("**".equals(left[i]) || "**".equals(right[i])) return true;
      if (!dynamic(left[i]) && !dynamic(right[i]) && !left[i].equals(right[i])) return false;
    }
    return left.length == right.length || "**".equals(left.length > i ? left[i] : right[i]);
  }

  private static boolean dynamic(String segment) {
    return segment.equals("*") || segment.startsWith("{");
  }
}
