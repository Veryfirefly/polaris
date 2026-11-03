package com.xsdq.polaris.domain.policy;


import com.xsdq.polaris.domain.model.role.PermissionEntity;

/**
 * @author XiaoYu
 * @since 2026/8/17 19:06
 */
public interface PermissionActionValidatePolicy {

  void validate(PermissionEntity entity) throws IllegalArgumentException;
}
