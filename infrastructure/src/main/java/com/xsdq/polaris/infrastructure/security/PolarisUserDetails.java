package com.xsdq.polaris.infrastructure.security;

import java.time.Duration;
import java.time.Instant;
import java.time.LocalDateTime;
import java.util.Collection;
import java.util.Set;

import com.fasterxml.jackson.annotation.JsonIgnore;
import com.xsdq.polaris.domain.model.user.UserStatus;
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
  private String email;
  private String contact;
  private String address;
  private String avatar;
  private LocalDateTime createTime;
  private LocalDateTime updateTime;
  private Set<Long> roleIds;

  private String token;
  private String userAgent;
  private String ipAddress;
  private long loginTimeMs;
  private long expireTimeMs;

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

  public boolean shouldLoadAuthorities() {
    return authorities == null || authorities.isEmpty();
  }

  @JsonIgnore
  public boolean canRenewal(Duration timeToRefresh) {
    Instant now = Instant.now();
    Instant expireInstant = Instant.ofEpochMilli(expireTimeMs);
    Duration absDiff = Duration.between(now, expireInstant).abs();
    return absDiff.compareTo(timeToRefresh) <= 0;
  }

  public void renewal(Duration timeToLive) {
    Instant newExpireTime = Instant.now().plus(timeToLive);
    setExpireTimeMs(newExpireTime.toEpochMilli());
  }
}
