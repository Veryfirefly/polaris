package com.xsdq.polaris.infrastructure.cache;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import java.io.Serializable;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDateTime;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import com.xsdq.polaris.infrastructure.security.PermissionGrantedAuthority;
import com.xsdq.polaris.infrastructure.security.PolarisUserDetails;

import org.junit.Test;
import org.springframework.security.core.GrantedAuthority;

public class UserDetailsCacheTest {

  private final ObjectMapper objectMapper = new ObjectMapper().registerModule(new JavaTimeModule());

  @Test
  public void fieldValuesRoundTrip() {
    PolarisUserDetails details = sample();

    Map<String, Serializable> fields = UserDetailsCache.toFieldValues(details, objectMapper);
    PolarisUserDetails restored = UserDetailsCache.fromFieldValues(fields, objectMapper);

    assertEquals(details.getId(), restored.getId());
    assertEquals(details.getAccount(), restored.getAccount());
    assertEquals(details.getNickname(), restored.getNickname());
    assertEquals(details.getStatus(), restored.getStatus());
    assertEquals(details.getEmail(), restored.getEmail());
    assertEquals(details.getContact(), restored.getContact());
    assertEquals(details.getAddress(), restored.getAddress());
    assertEquals(details.getAvatar(), restored.getAvatar());
    assertEquals(details.getToken(), restored.getToken());
    assertEquals(details.getUserAgent(), restored.getUserAgent());
    assertEquals(details.getIpAddress(), restored.getIpAddress());
    assertEquals(details.getLoginTimeMs(), restored.getLoginTimeMs());
    assertEquals(details.getExpireTimeMs(), restored.getExpireTimeMs());
    assertEquals(details.getRoleIds(), restored.getRoleIds());
    assertEquals(details.getCreateTime(), restored.getCreateTime());
    assertEquals(details.getUpdateTime(), restored.getUpdateTime());

    Set<GrantedAuthority> expected = new HashSet<>(details.getAuthorities());
    Set<GrantedAuthority> actual = new HashSet<>(restored.getAuthorities());
    assertEquals(expected, actual);
  }

  @Test
  public void passwordIsNeverCached() {
    PolarisUserDetails details = sample();
    details.setPassword("encoded-secret");

    Map<String, Serializable> fields = UserDetailsCache.toFieldValues(details, objectMapper);
    PolarisUserDetails restored = UserDetailsCache.fromFieldValues(fields, objectMapper);

    assertFalse(fields.containsKey("password"));
    assertNull(restored.getPassword());
  }

  @Test
  public void authoritiesAreReloadedAfterRoundTrip() {
    PolarisUserDetails details = sample();

    Map<String, Serializable> fields = UserDetailsCache.toFieldValues(details, objectMapper);
    PolarisUserDetails restored = UserDetailsCache.fromFieldValues(fields, objectMapper);

    assertFalse(restored.shouldLoadAuthorities());
  }

  @Test
  public void renewalOnlyInsideRefreshWindowBeforeExpiry() {
    PolarisUserDetails details = sample();
    Duration timeToRefresh = Duration.ofMinutes(30);

    // 距离过期还有1小时, 尚未进入刷新窗口
    details.setExpireTimeMs(Instant.now().plus(Duration.ofHours(1)).toEpochMilli());
    assertFalse(details.canRenewal(timeToRefresh));

    // 距离过期还有10分钟, 进入刷新窗口
    details.setExpireTimeMs(Instant.now().plus(Duration.ofMinutes(10)).toEpochMilli());
    assertTrue(details.canRenewal(timeToRefresh));

    // 已经过期10分钟, 不允许续期(修复旧版abs语义下的过期会话续期缺陷)
    details.setExpireTimeMs(Instant.now().minus(Duration.ofMinutes(10)).toEpochMilli());
    assertFalse(details.canRenewal(timeToRefresh));
    assertTrue(details.isExpired());
  }

  @Test
  public void renewalExtendsExpireTime() {
    PolarisUserDetails details = sample();
    details.setExpireTimeMs(Instant.now().plus(Duration.ofMinutes(5)).toEpochMilli());

    details.renewal(Duration.ofHours(1));

    Duration remaining = Duration.between(Instant.now(), Instant.ofEpochMilli(details.getExpireTimeMs()));
    assertTrue(remaining.compareTo(Duration.ofMinutes(59)) > 0);
    assertFalse(details.isExpired());
  }

  private PolarisUserDetails sample() {
    PolarisUserDetails details = new PolarisUserDetails();
    details.setId(1001L);
    details.setAccount("zhangsan");
    details.setNickname("张三");
    details.setStatus((short) 1);
    details.setEmail("zhangsan@example.com");
    details.setContact("13800000000");
    details.setAddress("上海市浦东新区");
    details.setAvatar("avatar.png");
    details.setToken("header.payload.signature");
    details.setUserAgent("Mozilla/5.0");
    details.setIpAddress("127.0.0.1");
    details.setLoginTimeMs(Instant.now().toEpochMilli());
    details.setExpireTimeMs(Instant.now().plus(Duration.ofHours(1)).toEpochMilli());
    details.setCreateTime(LocalDateTime.of(2026, 1, 1, 8, 0));
    details.setUpdateTime(LocalDateTime.of(2026, 6, 1, 8, 0));

    Set<Long> roleIds = new HashSet<>();
    roleIds.add(11L);
    roleIds.add(22L);
    details.setRoleIds(roleIds);

    Set<GrantedAuthority> authorities = new HashSet<>();
    authorities.add(new PermissionGrantedAuthority("用户查询", "user:query"));
    authorities.add(new PermissionGrantedAuthority("用户新增", "user:create"));
    details.setAuthorities(authorities);

    return details;
  }
}
