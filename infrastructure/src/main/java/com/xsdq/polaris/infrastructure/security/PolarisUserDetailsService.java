package com.xsdq.polaris.infrastructure.security;

import java.util.Collection;
import java.util.Set;
import java.util.stream.Collectors;

import com.xsdq.polaris.application.dto.PermissionDTO;
import com.xsdq.polaris.application.dto.RoleDTO;
import com.xsdq.polaris.application.dto.UserDTO;
import com.xsdq.polaris.application.service.AuthAppService;
import com.xsdq.polaris.common.errors.BizCode;
import com.xsdq.polaris.common.errors.BizException;

import org.springframework.security.authentication.DisabledException;
import org.springframework.security.authentication.InsufficientAuthenticationException;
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
    try {
      UserDTO userDTO = authAppService.loadUserForAuth(username);

      Set<RoleDTO> roles = userDTO.roles();
      if (roles == null || roles.isEmpty()) {
        // todo 抛出异常需再确认
        throw new UsernameNotFoundException(username);
      }

      PolarisUserDetails userDetails = new PolarisUserDetails();
      userDetails.setId(userDTO.userId());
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

      Collection<GrantedAuthority> authorities = userDTO.permissions()
              .stream()
              .map(this::createAuthority)
              .collect(Collectors.toSet());

      userDetails.setAuthorities(authorities);

      return userDetails;
    } catch (BizException e) {
      BizCode bizCode = e.getBizCode();
      if (bizCode == BizCode.USER_NOT_FOUND) {
        throw new UsernameNotFoundException("用户名或密码错误");
      }

      if (bizCode == BizCode.USER_FROZEN) {
        throw new DisabledException("用户已冻结");
      }

      // todo 抛出异常需再确认
      throw new InsufficientAuthenticationException("");
    }
  }

  private GrantedAuthority createAuthority(PermissionDTO permission) {
    return new PermissionGrantedAuthority(permission.name(), permission.entity());
  }
}
