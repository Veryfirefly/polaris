package com.xsdq.polaris.infrastructure.cache;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import com.xsdq.polaris.infrastructure.security.PolarisUserDetails;
import org.springframework.data.redis.core.ScanOptions;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.script.DefaultRedisScript;

import java.time.Duration;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;

/** 会话按用户和版本隔离，延迟清理、续期和失败的登录均不能覆盖更新的版本。 */
public class UserDetailsCache {
  private static final String PREFIX = "polaris:sessions:";
  private static final DefaultRedisScript<Long> ACTIVATE = new DefaultRedisScript<>("""
      local data = redis.call('GET', KEYS[1])
      if not data then return 0 end
      redis.call('HSET', KEYS[2], 'data', data, 'sid', ARGV[1], 'expires', ARGV[2])
      redis.call('PEXPIREAT', KEYS[2], ARGV[2])
      redis.call('DEL', KEYS[1])
      return 1
      """, Long.class);
  private static final DefaultRedisScript<Long> RENEW = new DefaultRedisScript<>("""
      if redis.call('HGET', KEYS[1], 'sid') ~= ARGV[1] then return 0 end
      local previous = tonumber(redis.call('HGET', KEYS[1], 'expires'))
      if previous < tonumber(ARGV[2]) then
        redis.call('HSET', KEYS[1], 'expires', ARGV[2])
        redis.call('PEXPIREAT', KEYS[1], ARGV[2])
      end
      return 1
      """, Long.class);

  private final StringRedisTemplate redis;
  private final ObjectMapper objectMapper;

  public UserDetailsCache(StringRedisTemplate redis, ObjectMapper objectMapper) {
    this.redis = redis;
    this.objectMapper = objectMapper;
  }

  public void prepare(PolarisUserDetails details) {
    try {
      var fields = toFieldValues(details, objectMapper);
      redis.opsForValue().set(candidate(details), objectMapper.writeValueAsString(fields), Duration.ofMinutes(1));
    } catch (JsonProcessingException ex) {
      throw new IllegalStateException("无法序列化候选会话", ex);
    }
  }

  public void activate(PolarisUserDetails details) {
    var keys = List.of(candidate(details), key(details.getId(), details.getSessionVersion()));
    Long result = redis.execute(ACTIVATE, keys, details.getSessionId(), Long.toString(details.getExpireTimeMs()));
    if (!Long.valueOf(1).equals(result)) throw new IllegalStateException("候选会话已过期");
  }

  public PolarisUserDetails find(long userId, long version) {
    return read(key(userId, version));
  }

  private PolarisUserDetails read(String key) {
    List<Object> fields = redis.opsForHash().multiGet(key, List.of("data", "expires"));
    if (fields.get(0) == null || fields.get(1) == null) return null;
    try {
      var details = objectMapper.readValue((String) fields.get(0), PolarisUserDetails.class);
      details.setExpireTimeMs(Long.parseLong((String) fields.get(1)));
      return details;
    } catch (JsonProcessingException ex) {
      throw new IllegalStateException("无法加载会话", ex);
    }
  }

  public boolean renew(PolarisUserDetails details) {
    var keys = List.of(key(details.getId(), details.getSessionVersion()));
    return Long.valueOf(1).equals(redis.execute(RENEW, keys,
        details.getSessionId(), Long.toString(details.getExpireTimeMs())));
  }

  public void evict(long userId, long version) {
    redis.delete(key(userId, version));
  }

  public Collection<PolarisUserDetails> findAll() {
    var sessions = new ArrayList<PolarisUserDetails>();
    try (var keys = redis.scan(ScanOptions.scanOptions().match(PREFIX + "*").count(100).build())) {
      while (keys.hasNext()) {
        var details = read(keys.next());
        if (details != null && !details.isExpired()) sessions.add(details);
      }
    }
    return sessions;
  }

  private static String candidate(PolarisUserDetails details) {
    return "polaris:candidate:{" + details.getId() + "}:" + details.getSessionId();
  }

  private static String key(long userId, long version) {
    return PREFIX + "{" + userId + "}:" + version;
  }

  static ObjectNode toFieldValues(PolarisUserDetails details, ObjectMapper mapper) {
    ObjectNode fields = mapper.valueToTree(details);
    fields.remove(List.of("password", "token", "authorities"));
    return fields;
  }
}
