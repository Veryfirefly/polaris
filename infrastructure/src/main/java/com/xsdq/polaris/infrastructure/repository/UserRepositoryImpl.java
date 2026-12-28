package com.xsdq.polaris.infrastructure.repository;

import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.xsdq.polaris.application.security.OperatorContext;
import com.xsdq.polaris.common.errors.BizCode;
import com.xsdq.polaris.common.errors.BizException;
import com.xsdq.polaris.common.response.PageData;
import com.xsdq.polaris.domain.identity.model.role.RoleId;
import com.xsdq.polaris.domain.identity.model.tenant.TenantId;
import com.xsdq.polaris.domain.identity.model.user.Account;
import com.xsdq.polaris.domain.identity.model.user.Email;
import com.xsdq.polaris.domain.identity.model.user.User;
import com.xsdq.polaris.domain.identity.model.user.UserId;
import com.xsdq.polaris.domain.identity.repository.UserRepository;
import com.xsdq.polaris.infrastructure.mapper.UserMapper;
import com.xsdq.polaris.infrastructure.mapper.UserRoleRelationMapper;
import com.xsdq.polaris.infrastructure.persistence.UserPO;
import com.xsdq.polaris.infrastructure.persistence.assembler.UserAssembler;
import com.xsdq.polaris.infrastructure.repository.support.RelationSynchronizer;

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
  private final OperatorContext operator;
  private final RelationSynchronizer userRoles;

  public UserRepositoryImpl(UserMapper userMapper, UserRoleRelationMapper userRoleRelationMapper,
                            OperatorContext operator) {
    this.userMapper = userMapper;
    this.operator = operator;
    this.userRoles = new RelationSynchronizer(userRoleRelationMapper);
  }

  @Override
  public Optional<User> findById(UserId id) {
    return Optional.ofNullable(userMapper.selectById(id.value())).map(this::assemble);
  }

  @Override
  public Optional<User> findByAccount(Account account) {
    return Optional.ofNullable(userMapper.selectByAccount(account.value())).map(this::assemble);
  }

  @Override
  public Optional<User> findByEmail(Email email) {
    return Optional.ofNullable(userMapper.selectByEmail(email.address())).map(this::assemble);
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
    return new PageData<>(assemble(result.getRecords()), page, size, result.getTotal());
  }

  @Override
  public List<User> findAll() {
    return assemble(userMapper.selectList(null));
  }

  private User assemble(UserPO record) {
    return UserAssembler.toDomain(record, userRoles.load(record.getId()));
  }

  private List<User> assemble(List<UserPO> records) {
    var roles = userRoles.load(records.stream().map(UserPO::getId).toList());
    return records.stream()
        .map(po -> UserAssembler.toDomain(po, roles.getOrDefault(po.getId(), Set.of()))).toList();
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
    userRoles.sync(userId, user.getRoleIds().stream().map(RoleId::value).collect(Collectors.toSet()),
        operator.currentId().value());
    return UserId.of(userId);
  }

  @Override
  public boolean advanceSessionVersion(User user) {
    return userMapper.advanceSessionVersion(user.getUserId().value(), user.getSessionVersion() - 1,
        user.isNormal()) == 1;
  }

  @Override
  public void remove(User user) {
    long id = user.getUserId().value();
    long actorId = operator.currentId().value();
    userRoles.sync(id, Set.of(), actorId);
    userMapper.archiveById(id, actorId);
  }
}
