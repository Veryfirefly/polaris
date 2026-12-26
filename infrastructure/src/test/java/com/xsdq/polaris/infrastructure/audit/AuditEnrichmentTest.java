package com.xsdq.polaris.infrastructure.audit;

import java.util.HashMap;
import org.junit.Test;
import static org.junit.Assert.*;

public class AuditEnrichmentTest {
  @Test
  public void unknownLocationDoesNotPreventDeviceParsing() {
    var parser = new AuditEnrichment("", "");
    var desktop = parser.describe("127.0.0.1", "Mozilla/5.0 (Windows NT 10.0; Win64; x64) Chrome/142.0.0.0");
    assertEquals("DESKTOP", desktop.get("deviceType"));
    assertEquals("Chrome", desktop.get("browser"));
    assertNull(desktop.get("country"));
    assertEquals("TABLET", parser.describe("::1", "Mozilla/5.0 (iPad) Mobile").get("deviceType"));
    assertEquals("MOBILE", parser.describe("::1", "Mozilla/5.0 (iPhone) Mobile").get("deviceType"));
    assertEquals("UNKNOWN", parser.describe("::1", null).get("deviceType"));
  }

  @Test
  public void locationsSupportOptionalDistrictsAndMissingValues() {
    var data = new HashMap<String, String>();
    AuditEnrichment.addLocation(data, "中国|广东|广州|0|CN|天河");
    assertEquals("广州", data.get("city"));
    assertEquals("天河", data.get("district"));
    assertNull(data.get("isp"));
    data.clear();
    AuditEnrichment.addLocation(data, "United States|California|0|Google LLC|US");
    assertEquals("Google LLC", data.get("isp"));
    assertNull(data.get("district"));
    assertNull(data.get("city"));
  }
}
