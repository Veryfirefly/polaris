package com.xsdq.polaris.infrastructure.repository;

import com.xsdq.polaris.application.security.OperatorContext;
import com.xsdq.polaris.domain.model.user.UserId;
import org.junit.Test;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;

import java.util.*;

import static com.xsdq.polaris.infrastructure.repository.RelationHistory.Relation.ROLE_PERMISSION;
import static org.junit.Assert.*;

public class RelationHistoryTest {
  private final Set<Long> current = new HashSet<>();
  private final List<Map<String, ?>> archived = new ArrayList<>();
  private final List<Object[]> created = new ArrayList<>();

  private final JdbcTemplate inserts = new JdbcTemplate() {
    @Override public int[] batchUpdate(String sql, List<Object[]> values) {
      assertTrue(sql.startsWith("INSERT INTO role_permission_relations"));
      created.addAll(values);
      return new int[values.size()];
    }
  };

  private final NamedParameterJdbcTemplate database = new NamedParameterJdbcTemplate(inserts) {
    @Override public int update(String sql, Map<String, ?> args) {
      assertTrue(sql.contains("deleted_at IS NULL"));
      assertTrue(sql.contains("deleted_by = :actor"));
      archived.add(args);
      return 1;
    }
  };

  private final OperatorContext operator = new OperatorContext() {
    @Override public UserId currentId() { return UserId.of(42L); }
    @Override public void lockAdministration() {}
  };

  private final RelationHistory history = new RelationHistory(database, operator) {
    @Override public Map<Long, Set<Long>> load(Relation relation, Collection<Long> owners) {
      return Map.of(8L, current);
    }
  };

  @Test public void profileEditDoesNotRewriteUnchangedGrants() {
    current.addAll(Set.of(1L, 2L));
    history.sync(ROLE_PERMISSION, 8, Set.of(2L, 1L));
    assertTrue(created.isEmpty());
    assertTrue(archived.isEmpty());
  }

  @Test public void revocationIsAuditedAndRegrantCreatesAnotherRow() {
    current.addAll(Set.of(1L, 2L));
    history.sync(ROLE_PERMISSION, 8, Set.of(2L, 3L));
    assertEquals(List.of(Map.of("owner", 8L, "actor", 42L, "removed", Set.of(1L))), archived);
    assertEquals(1, created.size());
    assertArrayEquals(new Object[]{8L, 3L, 42L}, created.getFirst());
    current.remove(1L);
    current.add(3L);
    history.sync(ROLE_PERMISSION, 8, Set.of(1L, 2L, 3L));
    assertEquals(1, archived.size());
    assertEquals(2, created.size());
    assertArrayEquals(new Object[]{8L, 1L, 42L}, created.getLast());
  }
}
