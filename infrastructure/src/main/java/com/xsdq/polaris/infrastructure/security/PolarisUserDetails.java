package com.xsdq.polaris.infrastructure.security;

import java.time.Duration;
import java.time.Instant;
import java.time.LocalDateTime;
import java.util.Collection;
import java.util.Set;

import com.fasterxml.jackson.annotation.JsonIgnore;
import com.fasterxml.jackson.databind.annotation.JsonDeserialize;
import com.xsdq.polaris.application.identity.policy.LoginRestriction;
import com.xsdq.polaris.domain.identity.model.user.UserStatus;
import com.xsdq.polaris.infrastructure.cache.CacheAbility;
import lombok.Data;

import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;

@Data
public class PolarisUserDetails implements UserDetails, CacheAbility {

  private Long id;
  private String account;
  private String password;
  private String nickname;
  private Short status;
  @JsonIgnore private LoginRestriction loginRestriction;
  private String email;
  private String contact;
  private String address;
  private String avatar;
  private LocalDateTime createTime;
  private LocalDateTime updateTime;
  private Set<Long> roleIds;
  private boolean systemAdmin;

  private long sessionVersion;
  private String sessionId;
  private String token;
  private String userAgent;
  private String ipAddress;
  private long loginTimeMs;
  private long expireTimeMs;

  @JsonDeserialize(contentAs = PermissionGrantedAuthority.class)
  private Collection<GrantedAuthority> authorities;

  @Override
  public Collection<? extends GrantedAuthority> getAuthorities() {
    return authorities;
  }

  @JsonIgnore
  @Override
  public String getPassword() {
    return password;
  }

  @JsonIgnore
  @Override
  public String getUsername() {
    return account;
  }

  @JsonIgnore
  @Override
  public boolean isAccountNonExpired() {
    return true;
  }

  @JsonIgnore
  @Override
  public boolean isAccountNonLocked() {
    return true;
  }

  @JsonIgnore
  @Override
  public boolean isCredentialsNonExpired() {
    return true;
  }

  @JsonIgnore
  @Override
  public boolean isEnabled() {
    return UserStatus.of(status) == UserStatus.NORMAL;
  }

  @JsonIgnore
  public boolean canRenewal(Duration timeToRefresh) {
    Duration remaining = Duration.between(Instant.now(), Instant.ofEpochMilli(expireTimeMs));
    // 已过期的会话不允许续期, 仅在剩余有效期进入刷新窗口时才续期.
    return !remaining.isNegative() && remaining.compareTo(timeToRefresh) <= 0;
  }

  @JsonIgnore
  public boolean isExpired() {
    return Instant.now().isAfter(Instant.ofEpochMilli(expireTimeMs));
  }

  public void renewal(Duration timeToLive) {
    Instant newExpireTime = Instant.now().plus(timeToLive);
    setExpireTimeMs(newExpireTime.toEpochMilli());
  }
}
