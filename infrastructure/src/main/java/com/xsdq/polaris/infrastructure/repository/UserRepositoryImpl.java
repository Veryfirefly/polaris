package com.xsdq.polaris.infrastructure.repository;

import java.util.List;
import static com.xsdq.polaris.infrastructure.repository.RelationHistory.Relation.USER_ROLE;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.xsdq.polaris.common.errors.BizCode;
import com.xsdq.polaris.common.errors.BizException;
import com.xsdq.polaris.common.response.PageData;
import com.xsdq.polaris.domain.model.role.RoleId;
import com.xsdq.polaris.domain.model.tenant.TenantId;
import com.xsdq.polaris.domain.model.user.Account;
import com.xsdq.polaris.domain.model.user.Email;
import com.xsdq.polaris.domain.model.user.User;
import com.xsdq.polaris.domain.model.user.UserId;
import com.xsdq.polaris.domain.repository.UserRepository;
import com.xsdq.polaris.infrastructure.mapper.UserMapper;
import com.xsdq.polaris.infrastructure.mapper.UserRoleRelationMapper;
import com.xsdq.polaris.infrastructure.persistence.UserPO;
import com.xsdq.polaris.infrastructure.persistence.assembler.UserAssembler;

import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Repository;
import org.springframework.util.StringUtils;

/**
 * @author XiaoYu
 * @since 2026/8/11 18:07
 */
@Repository
public class UserRepositoryImpl implements UserRepository {

  private final UserMapper userMapper;
  private final UserRoleRelationMapper userRoleRelationMapper;

  private final RelationHistory history;

  public UserRepositoryImpl(UserMapper userMapper, UserRoleRelationMapper userRoleRelationMapper,
                            RelationHistory history) {
    this.history = history;
    this.userMapper = userMapper;
	this.userRoleRelationMapper = userRoleRelationMapper;
  }

  @Override
  public Optional<User> findById(UserId id) {
    UserPO userPO = userMapper.selectById(id.value());
    if (userPO == null)
      return Optional.empty();

    Set<Long> roleIds = userRoleRelationMapper.selectRoleIdsByUserId(id.value());

    return Optional.of(UserAssembler.toDomain(userPO, roleIds));
  }

  @Override
  public Optional<User> findByAccount(Account account) {
    UserPO userPO = userMapper.selectByAccount(account.value());
    if (userPO == null)
      return Optional.empty();

    Set<Long> roleIds = userRoleRelationMapper.selectRoleIdsByUserId(userPO.getId());

    return Optional.of(UserAssembler.toDomain(userPO, roleIds));
  }

  @Override
  public Optional<User> findByEmail(Email email) {
    UserPO userPO = userMapper.selectByEmail(email.address());
    if (userPO == null)
      return Optional.empty();

    Set<Long> roleIds = userRoleRelationMapper.selectRoleIdsByUserId(userPO.getId());

    return Optional.of(UserAssembler.toDomain(userPO, roleIds));
  }

  @Override
  public PageData<User> findPage(String keyword, Short status, int page, int size) {
    LambdaQueryWrapper<UserPO> wrapper = new LambdaQueryWrapper<>();
    if (StringUtils.hasText(keyword)) {
      wrapper.and(condition -> condition.like(UserPO::getAccount, keyword)
          .or()
          .like(UserPO::getNickname, keyword));
    }
    if (status != null) {
      wrapper.eq(UserPO::getStatus, status);
    }
    wrapper.orderByAsc(UserPO::getId);

    Page<UserPO> result = userMapper.selectPage(new Page<>(page, size), wrapper);
    var roles = history.load(USER_ROLE, result.getRecords().stream().map(UserPO::getId).toList());
    List<User> users = result.getRecords().stream()
        .map(po -> UserAssembler.toDomain(po, roles.getOrDefault(po.getId(), Set.of()))).toList();

    return new PageData<>(users, page, size, result.getTotal());
  }

  @Override
  public List<User> findAll() {
    return userMapper.selectList(null)
        .stream()
        .map(userPO -> UserAssembler.toDomain(
            userPO,
            userRoleRelationMapper.selectRoleIdsByUserId(userPO.getId())))
        .toList();
  }

  @Override
  public List<User> findAll(TenantId tenantId) {
    throw new UnsupportedOperationException("Not supported yet.");
  }

  @Override
  public boolean hasOtherActiveMember(RoleId roleId, UserId excluded) {
    return userMapper.hasOtherActiveMember(roleId.value(), excluded.value());
  }

  @Override
  public UserId save(User user) {
    UserPO userPO = UserAssembler.toPO(user);
    try {
      userMapper.insertOrUpdate(userPO);
    } catch (DuplicateKeyException exception) {
      // 账号唯一性由数据库唯一索引保证, 并发场景下以约束为准.
      throw new BizException(BizCode.ACCOUNT_EXISTS, "账号已存在");
    }

    long userId = userPO.getId();
    history.sync(USER_ROLE, userId, user.getRoleIds().stream().map(RoleId::value).collect(Collectors.toSet()));
    return UserId.of(userId);
  }

  @Override
  public void remove(User user) {
    history.sync(USER_ROLE, user.getUserId().value(), Set.of());
    history.archive(userMapper, user.getUserId().value());
  }
}
