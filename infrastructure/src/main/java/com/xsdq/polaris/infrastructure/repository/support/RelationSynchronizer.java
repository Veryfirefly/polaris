package com.xsdq.polaris.infrastructure.repository.support;

import com.xsdq.polaris.infrastructure.mapper.RelationMapper;
import com.xsdq.polaris.infrastructure.persistence.RelationRow;

import java.util.Collection;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** 只写入关联差异，重新授权时插入新记录，保留已归档的历史。 */
public final class RelationSynchronizer {
  private final RelationMapper mapper;

  public RelationSynchronizer(RelationMapper mapper) {
    this.mapper = mapper;
  }

  public Map<Long, Set<Long>> load(Collection<Long> ownerIds) {
    if (ownerIds.isEmpty()) return Map.of();
    Map<Long, Set<Long>> result = new HashMap<>();
    for (RelationRow row : mapper.selectActive(ownerIds)) {
      result.computeIfAbsent(row.ownerId(), ignored -> new HashSet<>()).add(row.targetId());
    }
    return result;
  }

  public Set<Long> load(long ownerId) {
    return load(List.of(ownerId)).getOrDefault(ownerId, Set.of());
  }

  public void sync(long ownerId, Set<Long> desired, long actorId) {
    Set<Long> current = load(ownerId);
    Set<Long> removed = new HashSet<>(current);
    removed.removeAll(desired);
    if (!removed.isEmpty()) mapper.archiveTargets(ownerId, removed, actorId);

    List<Long> added = desired.stream().filter(id -> !current.contains(id)).toList();
    if (!added.isEmpty()) mapper.insertTargets(ownerId, added, actorId);
  }
}
