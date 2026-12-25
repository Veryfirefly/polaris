package com.xsdq.polaris.infrastructure.repository.support;

import com.xsdq.polaris.infrastructure.mapper.RelationMapper;
import com.xsdq.polaris.infrastructure.persistence.RelationRow;
import org.junit.Test;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.junit.Assert.*;

public class RelationSynchronizerTest {
  private record Change(long ownerId, Set<Long> targets, long actorId) {}

  private final List<RelationRow> current = new ArrayList<>();
  private final List<Change> archived = new ArrayList<>();
  private final List<Change> created = new ArrayList<>();
  private final RelationSynchronizer synchronizer = new RelationSynchronizer(new RelationMapper() {
    @Override public List<RelationRow> selectActive(Collection<Long> ownerIds) {
      assertFalse(ownerIds.isEmpty());
      return current.stream().filter(row -> ownerIds.contains(row.ownerId())).toList();
    }

    @Override public int archiveTargets(long ownerId, Collection<Long> targets, long actorId) {
      archived.add(new Change(ownerId, Set.copyOf(targets), actorId));
      current.removeIf(row -> row.ownerId() == ownerId && targets.contains(row.targetId()));
      return targets.size();
    }

    @Override public int insertTargets(long ownerId, Collection<Long> targets, long actorId) {
      created.add(new Change(ownerId, Set.copyOf(targets), actorId));
      targets.forEach(id -> current.add(new RelationRow(ownerId, id)));
      return targets.size();
    }
  });

  @Test public void loadGroupsActiveLinksByOwnerAndSkipsEmptyInput() {
    current.addAll(List.of(new RelationRow(8, 1), new RelationRow(9, 2), new RelationRow(8, 3)));
    assertTrue(synchronizer.load(List.of()).isEmpty());
    assertEquals(Map.of(8L, Set.of(1L, 3L), 9L, Set.of(2L)), synchronizer.load(List.of(8L, 9L)));
  }

  @Test public void profileEditDoesNotRewriteUnchangedGrants() {
    current.addAll(List.of(new RelationRow(8, 1), new RelationRow(8, 2)));
    synchronizer.sync(8, Set.of(2L, 1L), 42);
    assertTrue(created.isEmpty());
    assertTrue(archived.isEmpty());
  }

  @Test public void revocationIsAuditedAndRegrantCreatesAnotherRow() {
    current.addAll(List.of(new RelationRow(8, 1), new RelationRow(8, 2)));
    synchronizer.sync(8, Set.of(2L, 3L), 42);
    synchronizer.sync(8, Set.of(1L, 2L, 3L), 43);
    assertEquals(List.of(new Change(8, Set.of(1L), 42)), archived);
    assertEquals(List.of(new Change(8, Set.of(3L), 42), new Change(8, Set.of(1L), 43)), created);
  }

  @Test public void clearingOwnerDoesNotRevokeOtherOwners() {
    current.addAll(List.of(new RelationRow(8, 1), new RelationRow(8, 2), new RelationRow(9, 1)));
    synchronizer.sync(8, Set.of(), 42);
    assertEquals(List.of(new Change(8, Set.of(1L, 2L), 42)), archived);
    assertEquals(List.of(new RelationRow(9, 1)), current);
    assertTrue(created.isEmpty());
  }
}
