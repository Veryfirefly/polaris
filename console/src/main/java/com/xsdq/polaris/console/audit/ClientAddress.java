package com.xsdq.polaris.console.audit;

import jakarta.servlet.http.HttpServletRequest;
import java.net.InetAddress;
import java.util.*;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.web.util.matcher.IpAddressMatcher;
import org.springframework.stereotype.Component;

@Component
final class ClientAddress {
  private final List<IpAddressMatcher> proxies;

  ClientAddress(@Value("${polaris.audit.trusted-proxies:}") String cidrs) {
    proxies = Arrays.stream(cidrs.split(",")).map(String::trim).filter(s -> !s.isBlank())
        .map(IpAddressMatcher::new).toList();
  }

  String resolve(HttpServletRequest request) {
    String direct = request.getRemoteAddr();
    try {
      if (!trusted(direct)) return direct;
      String header = String.join(",", Collections.list(request.getHeaders("X-Forwarded-For")));
      if (header.isBlank() || header.length() > 2048) return direct;
      String[] addresses = header.split(",", -1);
      for (int i = addresses.length - 1; i >= 0; i--) {
        String ip = InetAddress.ofLiteral(addresses[i].trim()).getHostAddress();
        if (!trusted(ip)) return ip;
      }
    } catch (IllegalArgumentException ignored) {
      // 非法字面量不做 DNS 查询，退回直连地址。
    }
    return direct;
  }

  private boolean trusted(String address) {
    return proxies.stream().anyMatch(proxy -> proxy.matches(address));
  }
}
