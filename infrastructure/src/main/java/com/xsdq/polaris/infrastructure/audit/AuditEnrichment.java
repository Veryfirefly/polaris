package com.xsdq.polaris.infrastructure.audit;

import com.xsdq.polaris.infrastructure.http.useragent.UserAgentParser;
import jakarta.annotation.PreDestroy;
import java.net.InetAddress;
import java.util.HashMap;
import java.util.Map;
import org.lionsoul.ip2region.service.Config;
import org.lionsoul.ip2region.service.Ip2Region;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

@Component
public class AuditEnrichment {
  private static final Logger LOG = LoggerFactory.getLogger(AuditEnrichment.class);
  private Ip2Region region;

  public AuditEnrichment(@Value("${polaris.audit.ipv4-xdb:}") String ipv4,
                         @Value("${polaris.audit.ipv6-xdb:}") String ipv6) {
    Config v4 = config(ipv4, true);
    Config v6 = config(ipv6, false);
    if (v4 == null && v6 == null) return;
    try {
      region = Ip2Region.create(v4, v6);
    } catch (Exception failure) {
      LOG.warn("event=audit_region_unavailable error={}", failure.getClass().getSimpleName());
    }
  }

  private Config config(String path, boolean ipv4) {
    if (path.isBlank()) return null;
    try {
      var config = Config.custom().setCachePolicy(Config.VIndexCache).setSearchers(2).setXdbPath(path);
      return ipv4 ? config.asV4() : config.asV6();
    } catch (Exception failure) {
      LOG.warn("event=audit_region_unavailable family={} error={}", ipv4 ? 4 : 6, failure.getClass().getSimpleName());
      return null;
    }
  }

  @PreDestroy
  void close() throws InterruptedException {
    if (region != null) region.close();
  }

  Map<String, String> describe(String ip, String agent) {
    var result = new HashMap<String, String>();
    result.put("deviceType", "UNKNOWN");
    try {
      var ua = UserAgentParser.parse(agent);
      if (ua != null) {
        result.put("deviceType", UserAgentParser.deviceType(agent, ua));
        result.put("os", ua.getOs().getName());
        result.put("osVersion", ua.getOsVersion());
        result.put("platform", ua.getPlatform().getName());
        result.put("browser", ua.getBrowser().getName());
        result.put("browserVersion", ua.getVersion());
        result.put("engine", ua.getEngine().getName());
        result.put("engineVersion", ua.getEngineVersion());
      }
    } catch (RuntimeException failure) {
      LOG.warn("event=audit_device_unknown error={}", failure.getClass().getSimpleName());
    }
    if (region != null) {
      try {
        InetAddress address = InetAddress.ofLiteral(ip);
        if (!address.isAnyLocalAddress() && !address.isLoopbackAddress() && !address.isSiteLocalAddress()
            && !address.isLinkLocalAddress() && !address.isMulticastAddress()
            && !(address.getAddress().length == 16 && (address.getAddress()[0] & 0xfe) == 0xfc)) {
          addLocation(result, region.search(address.getAddress()));
        }
      } catch (InterruptedException ex) {
        Thread.currentThread().interrupt();
      } catch (Exception failure) {
        LOG.debug("event=audit_region_unknown error={}", failure.getClass().getSimpleName());
      }
    }
    result.replaceAll((k, v) -> v == null || v.length() <= 64 ? v : v.substring(0, 64));
    return result;
  }

  static void addLocation(Map<String, String> result, String region) {
    if (region == null || region.contains("内网")) return;
    String[] parts = region.split("\\|", -1);
    // 官方 xdb 第 5 列是国家代码，扩展库可在其后追加区县。
    String[] keys = {"country", "province", "city", "isp", "", "district"};
    for (int i = 0; i < Math.min(keys.length, parts.length); i++) {
      if (!keys[i].isEmpty() && !parts[i].isBlank() && !"0".equals(parts[i])) result.put(keys[i], parts[i]);
    }
  }
}
