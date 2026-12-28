package com.xsdq.polaris.application.identity.dto.permission;

/**
 * 受权限保护的接口定义: 由菜单(API资源)与权限关联而来, 供授权管理器做请求匹配.
 *
 * @param path 接口路径(支持路径模式, 如 /api/user/&#123;userId&#125;)
 * @param method HTTP请求方法
 * @param permissionCode 访问该接口所需的权限码
 * @author XiaoYu
 * @since 2026/12/2 22:55
 */
public record ApiPermissionDTO(String path, String method, String permissionCode, String title) {
  public ApiPermissionDTO(String path, String method, String permissionCode) {
    this(path, method, permissionCode, null);
  }
}
