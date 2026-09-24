package com.xsdq.polaris.infrastructure.repository;


import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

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

import org.springframework.stereotype.Repository;

/**
 * @author XiaoYu
 * @since 2026/8/11 18:07
 */
@Repository
public class UserRepositoryImpl implements UserRepository {

  private final UserMapper userMapper;
  private final UserRoleRelationMapper userRoleRelationMapper;

  public UserRepositoryImpl(UserMapper userMapper, UserRoleRelationMapper userRoleRelationMapper) {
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
  public List<User> findAll(TenantId tenantId) {
    return userMapper.selectByTenantId(tenantId.value())
            .stream()
            .map(po -> UserAssembler.toDomain(po, userRoleRelationMapper.selectRoleIdsByUserId(po.getId())))
            .toList();
  }

  @Override
  public void save(User user) {
    UserPO userPO = UserAssembler.toPO(user);
    userMapper.insertOrUpdate(userPO);

    long userId = user.getUserId().value();
    userRoleRelationMapper.deleteByUserId(userId);

    Set<RoleId> roleIds = user.getRoleIds();
    if (!roleIds.isEmpty()) {
      userRoleRelationMapper.batchInsertUserRoleRelations(
              userId,
              roleIds.stream()
                      .map(RoleId::value)
                      .collect(Collectors.toSet())
      );
    }
  }

  @Override
  public void remove(User user) {
    userMapper.deleteById(user.getUserId().value());
    userRoleRelationMapper.deleteByUserId(user.getUserId().value());
  }

}
