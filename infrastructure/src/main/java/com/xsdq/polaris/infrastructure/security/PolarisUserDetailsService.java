package com.xsdq.polaris.infrastructure.security;

import java.util.Set;
import java.util.stream.Collectors;

import com.xsdq.polaris.application.dto.PermissionDTO;
import com.xsdq.polaris.application.dto.RoleDTO;
import com.xsdq.polaris.application.dto.UserDTO;
import com.xsdq.polaris.application.service.AuthAppService;
import com.xsdq.polaris.common.errors.BizCode;
import com.xsdq.polaris.common.errors.BizException;

import org.springframework.security.authentication.DisabledException;
import org.springframework.security.authentication.InternalAuthenticationServiceException;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;

public class PolarisUserDetailsService implements UserDetailsService {

  private final AuthAppService authAppService;

  public PolarisUserDetailsService(AuthAppService authAppService) {
    this.authAppService = authAppService;
  }

  @Override
  public UserDetails loadUserByUsername(String username) throws UsernameNotFoundException {
    UserDTO userDTO;
    try {
      userDTO = authAppService.loadUserForAuth(username);
    } catch (BizException e) {
      throw translateAuthFailure(e);
    }

    if (userDTO.permissions().isEmpty()) {
      // 需求约定: 未分配角色或权限的用户禁止进入系统.
      throw new DisabledException("用户未分配角色或权限, 禁止登录");
    }

    return assembleUserDetails(userDTO);
  }

  private PolarisUserDetails assembleUserDetails(UserDTO userDTO) {
    Set<RoleDTO> roles = userDTO.roles();

    PolarisUserDetails userDetails = new PolarisUserDetails();
    userDetails.setId(userDTO.userId());
    userDetails.setSessionVersion(userDTO.sessionVersion());
    userDetails.setAccount(userDTO.account());
    userDetails.setPassword(userDTO.password());
    userDetails.setNickname(userDTO.nickname());
    userDetails.setEmail(userDTO.email());
    userDetails.setContact(userDTO.contact());
    userDetails.setAddress(userDTO.address());
    userDetails.setAvatar(userDTO.avatar());
    userDetails.setStatus(userDTO.status());
    userDetails.setCreateTime(userDTO.createTime());
    userDetails.setUpdateTime(userDTO.updateTime());

    Set<Long> roleIds = roles.stream()
            .map(RoleDTO::id)
            .collect(Collectors.toSet());
    userDetails.setRoleIds(roleIds);

    Set<GrantedAuthority> authorities = userDTO.permissions()
            .stream()
            .map(this::createAuthority)
            .collect(Collectors.toSet());
    userDetails.setAuthorities(authorities);

    return userDetails;
  }

  private GrantedAuthority createAuthority(PermissionDTO permission) {
    return new PermissionGrantedAuthority(permission.name(), permission.entity());
  }

  private static RuntimeException translateAuthFailure(BizException e) {
    BizCode bizCode = e.getBizCode();
    if (bizCode == BizCode.USER_NOT_FOUND) {
      // 对外统一提示, 避免账号枚举.
      return new UsernameNotFoundException("用户名或密码错误", e);
    }

    if (bizCode == BizCode.USER_FROZEN) {
      return new DisabledException("用户已冻结");
    }

    return new InternalAuthenticationServiceException("认证服务异常", e);
  }
}
