package com.xsdq.polaris.infrastructure.security;

import com.xsdq.polaris.application.dto.UserDTO;
import com.xsdq.polaris.application.service.AuthApplicationService;
import com.xsdq.polaris.domain.model.user.Account;

import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;

public class PolarisUserDetailsService implements UserDetailsService {

  private final AuthApplicationService authApplicationService;

  public PolarisUserDetailsService(AuthApplicationService authApplicationService) {
	this.authApplicationService = authApplicationService;
  }

  @Override
  public UserDetails loadUserByUsername(String username) throws UsernameNotFoundException {
    UserDTO userDTO = authApplicationService.loadUserForAuth(Account.of(username));

    PolarisUserDetails userDetails = new PolarisUserDetails();
    userDetails.setId(userDTO.userId());
    userDetails.setTenantId(userDTO.tenantId());
    userDetails.setAccount(userDTO.account());
    userDetails.setPassword(userDTO.password());
    userDetails.setNickname(userDTO.nickname());
    userDetails.setEmail(userDTO.email());
    userDetails.setContact(userDTO.contact());
    userDetails.setAddress(userDTO.address());
    userDetails.setAvatar(userDTO.avatar());
    userDetails.setStatus(userDTO.status());
    userDetails.setRoleIds(userDTO.roleIds());
    userDetails.setCreateTime(userDTO.createTime());
    userDetails.setUpdateTime(userDTO.updateTime());

    return userDetails;
  }
}
