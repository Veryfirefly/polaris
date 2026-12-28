package com.xsdq.polaris.domain.identity.repository;

import com.xsdq.polaris.domain.identity.model.role.RoleId;
import com.xsdq.polaris.common.annotation.LaterSupported;
import com.xsdq.polaris.common.response.PageData;
import com.xsdq.polaris.domain.identity.model.tenant.TenantId;
import com.xsdq.polaris.domain.identity.model.user.Account;
import com.xsdq.polaris.domain.identity.model.user.Email;
import com.xsdq.polaris.domain.identity.model.user.User;
import com.xsdq.polaris.domain.identity.model.user.UserId;

import java.util.List;
import java.util.Optional;

/**
 * @author XiaoYu
 * @since 2026/8/11 15:48
 */
public interface UserRepository {

  Optional<User> findById(UserId id);

  Optional<User> findByAccount(Account account);

  Optional<User> findByEmail(Email email);

  /**
   * 分页查询用户(本版本不区分租户).
   *
   * @param keyword 账号/昵称关键字, 可为空
   * @param status 用户状态, 可为空表示全部
   * @param page 页码(从1开始)
   * @param size 每页数量
   * @return 分页结果
   */
  PageData<User> findPage(String keyword, Short status, int page, int size);

  /**
   * 查询全部用户(本版本不区分租户).
   *
   * @return 用户集合
   */
  List<User> findAll();

  /**
   * 按租户查询用户, 租户隔离尚未接入.
   *
   * @param tenantId 租户id
   * @return 用户集合
   */
  @LaterSupported
  List<User> findAll(TenantId tenantId);

  /**
   * 保存用户; 新建用户时由持久化层生成主键.
   *
   * @param user 用户
   * @return 用户id
   */
  boolean hasOtherActiveMember(RoleId roleId, UserId excluded);

  UserId save(User user);

  void remove(User user);

  /** 按上一个版本做条件更新，旧请求不能撤销已被替换的会话。 */
  boolean advanceSessionVersion(User user);
}
