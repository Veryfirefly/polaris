package com.xsdq.polaris.infrastructure.repository;

import com.baomidou.mybatisplus.core.conditions.update.UpdateWrapper;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.xsdq.polaris.application.security.OperatorContext;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Component;

import java.util.*;

@Component
public class RelationHistory {
  public enum Relation {
    USER_ROLE("user_role_relations", "user_id", "role_id"),
    ROLE_PERMISSION("role_permission_relations", "role_id", "permission_id"),
    DEPENDENCY("permission_dependencies", "permission_id", "required_id");

    private final String table;
    private final String owner;
    private final String target;

    Relation(String table, String owner, String target) {
      this.table = table;
      this.owner = owner;
      this.target = target;
    }
  }

  private final NamedParameterJdbcTemplate database;
  private final OperatorContext operator;

  public RelationHistory(NamedParameterJdbcTemplate database, OperatorContext operator) {
    this.database = database;
    this.operator = operator;
  }

  public <T> void archive(BaseMapper<T> mapper, long id) {
    mapper.update(null, new UpdateWrapper<T>().eq("id", id)
        .set("deleted_by", operator.currentId().value()).setSql("deleted_at = CURRENT_TIMESTAMP(6)"));
  }

  // 表名和列名只能来自枚举。关联读取按本页 ID 批量执行。
  public Map<Long, Set<Long>> load(Relation relation, Collection<Long> owners) {
    Map<Long, Set<Long>> result = new HashMap<>();
    if (!owners.isEmpty()) {
      String query = "SELECT %s, %s FROM %s WHERE %s IN (:ids) AND deleted_at IS NULL"
          .formatted(relation.owner, relation.target, relation.table, relation.owner);
      database.query(query, Map.of("ids", owners), row -> {
        result.computeIfAbsent(row.getLong(1), ignored -> new HashSet<>()).add(row.getLong(2));
      });
    }
    return result;
  }

  public void sync(Relation relation, long owner, Set<Long> desired) {
    Set<Long> current = load(relation, List.of(owner)).getOrDefault(owner, Set.of());
    Set<Long> removed = new HashSet<>(current);
    removed.removeAll(desired);
    long actor = operator.currentId().value();
    if (!removed.isEmpty()) {
      database.update("""
          UPDATE %s SET deleted_at = CURRENT_TIMESTAMP(6), deleted_by = :actor
          WHERE %s = :owner AND %s IN (:removed) AND deleted_at IS NULL
          """.formatted(relation.table, relation.owner, relation.target),
          Map.of("actor", actor, "owner", owner, "removed", removed));
    }
    List<Object[]> added = desired.stream().filter(id -> !current.contains(id))
        .map(id -> new Object[]{owner, id, actor}).toList();
    if (!added.isEmpty()) {
      database.getJdbcOperations().batchUpdate("INSERT INTO %s (%s, %s, create_by) VALUES (?, ?, ?)"
          .formatted(relation.table, relation.owner, relation.target), added);
    }
  }

  public void archiveRoleMembers(long roleId) {
    database.update("""
        UPDATE user_role_relations SET deleted_at = CURRENT_TIMESTAMP(6), deleted_by = :actor
        WHERE role_id = :id AND deleted_at IS NULL
        """, Map.of("actor", operator.currentId().value(), "id", roleId));
  }
}
