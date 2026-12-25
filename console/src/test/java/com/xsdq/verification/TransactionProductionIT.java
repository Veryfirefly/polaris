package com.xsdq.verification;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.xsdq.polaris.PolarisApplication;
import com.xsdq.polaris.application.command.ChangeUserStatusCommand;
import com.xsdq.polaris.application.command.CreateUserCommand;
import com.xsdq.polaris.application.command.SavePermissionCommand;
import com.xsdq.polaris.application.service.PermissionManagementService;
import com.xsdq.polaris.application.service.SessionAppService;
import com.xsdq.polaris.application.service.UserAppService;
import com.xsdq.polaris.application.transaction.WriteTransaction;
import com.xsdq.polaris.common.errors.BizException;
import com.xsdq.polaris.domain.model.role.PermissionId;
import com.xsdq.polaris.domain.model.role.RoleId;
import com.xsdq.polaris.domain.repository.PermissionRepository;
import com.xsdq.polaris.domain.repository.RoleRepository;
import com.xsdq.polaris.infrastructure.cache.RoleCache;
import com.xsdq.polaris.infrastructure.cache.UserDetailsCache;
import com.xsdq.polaris.infrastructure.mapper.CleanupTaskMapper;
import com.xsdq.polaris.infrastructure.mapper.UserMapper;
import com.xsdq.polaris.infrastructure.security.PolarisUserDetails;
import com.xsdq.polaris.infrastructure.security.TokenManager;
import com.xsdq.polaris.infrastructure.security.autoconfigure.PolarisSecurityProperties;
import com.xsdq.polaris.infrastructure.transaction.AdministrationLock;
import com.xsdq.polaris.infrastructure.transaction.CleanupOutbox;
import com.xsdq.polaris.infrastructure.transaction.CleanupTask;
import com.xsdq.polaris.infrastructure.transaction.CleanupWorker;
import io.jsonwebtoken.Jwts;
import org.apache.ibatis.session.SqlSession;
import org.junit.AfterClass;
import org.junit.BeforeClass;
import org.junit.Test;
import org.springframework.boot.builder.SpringApplicationBuilder;
import org.springframework.context.ConfigurableApplicationContext;
import org.springframework.data.redis.connection.lettuce.LettuceConnectionFactory;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.transaction.IllegalTransactionStateException;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.UnexpectedRollbackException;
import org.springframework.transaction.support.AbstractPlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.CyclicBarrier;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.BooleanSupplier;

import static org.junit.Assert.*;

/** 仅手工运行，使用隔离实例和 dev/migrations/README.md 中的合成数据。 */
public class TransactionProductionIT {
  private static ConfigurableApplicationContext context;
  private static UserMapper users;
  private static Probe probe;

  @BeforeClass
  public static void start() {
    int mysql = Integer.parseInt(System.getenv("POLARIS_TEST_MYSQL_PORT"));
    int redis = Integer.parseInt(System.getenv("POLARIS_TEST_REDIS_PORT"));
    String password = System.getenv("POLARIS_TEST_PASSWORD");
    assertTrue(mysql > 0 && mysql <= 65535 && mysql != 3306);
    assertTrue(redis > 0 && redis <= 65535 && redis != 6379);
    assertTrue(password != null && !password.isBlank());
    context = new SpringApplicationBuilder(PolarisApplication.class, Probe.class).run(
        "--server.port=0", "--server.address=127.0.0.1",
        "--spring.datasource.url=jdbc:mysql://127.0.0.1:" + mysql + "/polaris?useSSL=false&allowPublicKeyRetrieval=true",
        "--spring.datasource.username=root", "--spring.datasource.password=" + password,
        "--spring.data.redis.url=redis://127.0.0.1:" + redis,
        "--spring.data.redis.password=", "--polaris.cleanup.poll-ms=3600000",
        "--mybatis-plus.mapper-locations=classpath:/mapper/**.xml,classpath:/verification/Probe.xml",
        "--polaris.security.token.signing-key=" + UUID.randomUUID());
    users = context.getBean(UserMapper.class);
    probe = context.getBean(Probe.class);
    assertEquals("testadmin", users.selectById(1L).getAccount());
    assertEquals("testuser", users.selectById(2L).getAccount());
  }

  @AfterClass
  public static void stop() {
    if (context != null) context.close();
  }

  private static void asAdmin() {
    var admin = new PolarisUserDetails();
    admin.setId(1L);
    SecurityContextHolder.getContext().setAuthentication(
        new UsernamePasswordAuthenticationToken(admin, null, List.of()));
  }

  @Test
  public void httpLoginLogoutAndDeletionKeepTheExistingContract() throws Exception {
    asAdmin();
    try (var client = HttpClient.newHttpClient()) {
      var service = context.getBean(UserAppService.class);
      var mapper = context.getBean(ObjectMapper.class);
      var roles = service.retrieveUser(1).roleIds();
      String account = "http" + UUID.randomUUID().toString().substring(0, 8);
      String password = "Test5!" + UUID.randomUUID().toString().substring(0, 8);
      var user = service.createUser(new CreateUserCommand(account, password, "Test", null, null, null, roles));
      String api = "http://127.0.0.1:" + context.getEnvironment().getRequiredProperty("local.server.port") + "/api";
      var credentials = Map.of("account", account, "password", password);
      var login = HttpRequest.newBuilder(URI.create(api + "/auth/login"))
          .header("Content-Type", "application/json")
          .POST(HttpRequest.BodyPublishers.ofString(mapper.writeValueAsString(credentials))).build();
      for (boolean delete : new boolean[] {false, true}) {
        var response = client.send(login, HttpResponse.BodyHandlers.ofString());
        assertEquals(200, response.statusCode());
        var data = mapper.readTree(response.body()).path("data");
        assertEquals(3, data.size());
        assertEquals("Bearer", data.path("token_type").asText());
        assertTrue(data.path("expires_in").asLong() > 0);
        String token = "Bearer " + data.path("access_token").asText();
        var me = HttpRequest.newBuilder(URI.create(api + "/user")).header("Authorization", token).build();
        assertEquals(200, client.send(me, HttpResponse.BodyHandlers.discarding()).statusCode());
        if (delete) {
          service.deleteUser(user.userId());
        } else {
          var logout = HttpRequest.newBuilder(URI.create(api + "/auth/logout")).header("Authorization", token)
              .POST(HttpRequest.BodyPublishers.noBody()).build();
          assertEquals(200, client.send(logout, HttpResponse.BodyHandlers.discarding()).statusCode());
        }
        assertEquals(401, client.send(me, HttpResponse.BodyHandlers.discarding()).statusCode());
      }
    } finally {
      SecurityContextHolder.clearContext();
    }
  }

  @Test
  public void grantAndBothInvalidationsFollowTheOuterCommit() throws Exception {
    asAdmin();
    try {
      var service = context.getBean(PermissionManagementService.class);
      var roles = context.getBean(RoleRepository.class);
      var permissions = context.getBean(PermissionRepository.class);
      var cache = context.getBean(RoleCache.class);
      var sql = context.getBean(SqlSession.class);
      var admin = context.getBean(UserAppService.class).retrieveUser(1).roleIds().iterator().next();
      var role = roles.findById(RoleId.of(admin)).orElseThrow();
      cache.put(role);
      int before = sql.selectOne("probe.grantTasks");
      var code = "test:grant:" + UUID.randomUUID().toString().substring(0, 8);
      var command = new SavePermissionCommand(code, code, "", Set.of(), Set.of());
      var tx = new TransactionTemplate(context.getBean(PlatformTransactionManager.class));
      tx.setIsolationLevel(TransactionDefinition.ISOLATION_READ_COMMITTED);
      long rolledBack = tx.execute(status -> {
        long id = service.create(command);
        assertEquals(before + 2, (int) sql.selectOne("probe.grantTasks"));
        assertTrue(cache.find(admin).isPresent());
        status.setRollbackOnly();
        return id;
      });
      assertTrue(permissions.findById(PermissionId.of(rolledBack)).isEmpty());
      assertEquals(before, (int) sql.selectOne("probe.grantTasks"));
      assertTrue(cache.find(admin).isPresent());
      long id = service.create(command);
      await(() -> cache.find(admin).isEmpty() && "DONE:0".equals(sql.selectOne("probe.permissionTask", id)));
      assertTrue(roles.findById(RoleId.of(admin)).orElseThrow().hasPermission(PermissionId.of(id)));
    } finally {
      SecurityContextHolder.clearContext();
    }
  }

  @Test
  public void checkedFailuresRollbackDataAndTasksEvenWhenOuterCallerCatches() {
    var lock = context.getBean(AdministrationLock.class);
    var outbox = context.getBean(CleanupOutbox.class);
    assertThrows(IllegalTransactionStateException.class, lock::acquire);
    assertThrows(IllegalTransactionStateException.class, () -> outbox.role(0));
    long initial = version(1);
    assertThrows(IOException.class, probe::abort);
    var manager = context.getBean(AbstractPlatformTransactionManager.class);
    assertFalse(manager.isNestedTransactionAllowed());
    var outer = new TransactionTemplate(manager);
    outer.setIsolationLevel(TransactionDefinition.ISOLATION_READ_COMMITTED);
    assertThrows(UnexpectedRollbackException.class, () -> outer.executeWithoutResult(status ->
        assertThrows(IOException.class, probe::abort)));
    outer.setReadOnly(true);
    outer.executeWithoutResult(status -> {
      assertThrows(IllegalTransactionStateException.class, probe::abort);
      assertThrows(IllegalTransactionStateException.class, lock::acquire);
      assertThrows(IllegalTransactionStateException.class, () -> outbox.permission(0));
    });
    outer.setReadOnly(false);
    outer.setIsolationLevel(TransactionDefinition.ISOLATION_REPEATABLE_READ);
    outer.executeWithoutResult(status -> assertThrows(IllegalTransactionStateException.class, probe::abort));
    assertEquals(initial, version(1));
    assertEquals(0, (int) context.getBean(SqlSession.class).selectOne("probe.aborted"));
  }

  @Test
  public void deadlockReplaysOnlyTheRolledBackTransaction() throws Exception {
    for (int round = 0; round < 5; round++) {
      assertDeadlockRecovery();
    }
  }

  private void assertDeadlockRecovery() throws Exception {
    long a = version(3), b = version(4);
    var barrier = new CyclicBarrier(2);
    var left = new AtomicInteger();
    var right = new AtomicInteger();
    try (var pool = Executors.newFixedThreadPool(2)) {
      var one = pool.submit(() -> probe.swap(3, 4, left, barrier));
      var two = pool.submit(() -> probe.swap(4, 3, right, barrier));
      one.get(20, TimeUnit.SECONDS);
      two.get(20, TimeUnit.SECONDS);
    }
    assertEquals(3, left.get() + right.get());
    assertEquals(a + 2, version(3));
    assertEquals(b + 2, version(4));
  }

  @Test
  public void loginFreezeRecoveryAndLogoutAreVersionBound() throws Exception {
    var tokens = context.getBean(TokenManager.class);
    var cache = context.getBean(UserDetailsCache.class);
    var redis = context.getBean(LettuceConnectionFactory.class);
    var service = context.getBean(UserAppService.class);
    var key = context.getBean(PolarisSecurityProperties.class).getToken().signingKey();
    String legacy = Jwts.builder().subject("2").signWith(key).compact();
    assertNull(tokens.getUserDetails(TokenManager.ACCESS_TOKEN_PREFIX + legacy));
    String first = login(tokens, loadUser());
    PolarisUserDetails old = tokens.getUserDetails(first);
    assertNotNull(old);
    var sessions = context.getBean(SessionAppService.class);
    assertThrows(IllegalStateException.class, () -> sessions.login(2, old.getSessionVersion(), () -> {
      throw new IllegalStateException("候选会话激活失败");
    }));
    assertEquals(old.getSessionVersion(), version(2));
    assertNotNull(tokens.getUserDetails(first));
    long beforeRenewal = version(2);
    old.setExpireTimeMs(System.currentTimeMillis() + 30_000);
    assertNotNull(tokens.renewalToken(old));
    assertEquals(beforeRenewal, version(2));
    assertEquals(old.getExpireTimeMs(), cache.find(2, beforeRenewal).getExpireTimeMs());
    var candidates = List.of(loadUser(), loadUser());
    String winner;
    try (var pool = Executors.newFixedThreadPool(2)) {
      var barrier = new CyclicBarrier(2);
      var results = pool.invokeAll(candidates.stream().<java.util.concurrent.Callable<String>>map(candidate -> () -> {
        barrier.await(5, TimeUnit.SECONDS);
        try {
          return login(tokens, candidate);
        } catch (BizException conflict) {
          return "";
        }
      }).toList());
      String a = results.get(0).get(), b = results.get(1).get();
      assertTrue(a.isEmpty() ^ b.isEmpty());
      winner = a + b;
    }
    assertNull(tokens.getUserDetails(first));
    assertNull(tokens.renewalToken(old));
    tokens.removeUserDetails(old);
    PolarisUserDetails current = tokens.getUserDetails(winner);
    assertNotNull(current);
    long version = current.getSessionVersion();
    asAdmin();
    try {
      var candidate = loadUser();
      redis.stop();
      assertThrows(RuntimeException.class, () -> login(tokens, candidate));
      assertEquals(version, version(2));
      service.changeStatus(2, new ChangeUserStatusCommand((short) 0));
      assertEquals(version + 1, version(2));
      assertNull(tokens.getUserDetails(winner));
      await(() -> "PENDING:1".equals(task(version)));
      service.changeStatus(2, new ChangeUserStatusCommand((short) 1));
    } finally {
      redis.start();
      SecurityContextHolder.clearContext();
    }
    assertNotNull(cache.find(2, version));
    assertNull(tokens.getUserDetails(winner));
    String latest = login(tokens, loadUser());
    var worker = context.getBean(CleanupWorker.class);
    await(() -> {
      worker.poll();
      return "DONE:1".equals(task(version));
    });
    assertNull(cache.find(2, version));
    PolarisUserDetails active = tokens.getUserDetails(latest);
    assertNotNull(active);
    tokens.removeUserDetails(active);
    assertNull(tokens.getUserDetails(latest));
  }

  @Test
  public void expiredLeaseAndTerminalFailureCanBeRecoveredWithoutStaleAcknowledgement() throws Exception {
    var tasks = context.getBean(CleanupTaskMapper.class);
    var sql = context.getBean(SqlSession.class);
    var worker = context.getBean(CleanupWorker.class);
    var redis = context.getBean(LettuceConnectionFactory.class);
    String id = UUID.randomUUID().toString();
    String stale = UUID.randomUUID().toString();
    // 模拟进程在认领后退出，且此前已经失败七次。
    assertEquals(1, tasks.enqueue(new CleanupTask(id, CleanupTask.Kind.PERMISSION, 0, null, 0)));
    assertEquals(1, tasks.claim(id, stale));
    assertEquals(0, tasks.claim(id, "competing"));
    assertEquals(1, sql.update("probe.expireLease", id));
    try {
      redis.stop();
      worker.poll();
      await(() -> "FAILED:8".equals(sql.selectOne("probe.state", id)));
    } finally {
      redis.start();
    }
    assertEquals(0, tasks.complete(id, stale));
    assertFalse(tasks.due().contains(id));
    assertEquals(1, sql.update("probe.retry", id));
    assertEquals(0, sql.update("probe.retry", id));
    worker.poll();
    await(() -> "DONE:0".equals(sql.selectOne("probe.state", id)));
  }

  @Test
  public void lockTimeoutDoesNotRepeatTheUseCase() {
    var lock = context.getBean(AdministrationLock.class);
    var outer = new TransactionTemplate(context.getBean(PlatformTransactionManager.class));
    outer.setIsolationLevel(TransactionDefinition.ISOLATION_READ_COMMITTED);
    var attempts = new AtomicInteger();
    try (var pool = Executors.newSingleThreadExecutor()) {
      outer.executeWithoutResult(status -> {
        lock.acquire();
        var blocked = pool.submit(() -> probe.lock(lock, attempts));
        var failure = assertThrows(ExecutionException.class, () -> blocked.get(7, TimeUnit.SECONDS));
        assertTrue(failure.getCause() instanceof org.springframework.dao.DataAccessException);
      });
    }
    assertEquals(1, attempts.get());
  }

  private static String task(long version) {
    return context.getBean(SqlSession.class).selectOne("probe.sessionTask", version);
  }

  private static void await(BooleanSupplier condition) throws InterruptedException {
    long deadline = System.nanoTime() + TimeUnit.SECONDS.toNanos(15);
    while (!condition.getAsBoolean()) {
      if (System.nanoTime() >= deadline) fail("清理任务未在预期时间内完成");
      Thread.sleep(150);
    }
  }

  private static String login(TokenManager tokens, PolarisUserDetails user) {
    return TokenManager.ACCESS_TOKEN_PREFIX + tokens.createToken(user).token();
  }

  private static PolarisUserDetails loadUser() {
    return (PolarisUserDetails) context.getBean(UserDetailsService.class).loadUserByUsername("testuser");
  }

  private static long version(long id) {
    return users.selectById(id).getSessionVersion();
  }

  public static class Probe {
    private final CleanupOutbox outbox;
    private final UserMapper mapper;
    private final SqlSession sql;

    public Probe(CleanupOutbox outbox, UserMapper mapper, SqlSession sql) {
      this.sql = sql;
      this.outbox = outbox;
      this.mapper = mapper;
    }

    @WriteTransaction(replayable = true)
    public void lock(AdministrationLock lock, AtomicInteger attempts) {
      attempts.incrementAndGet();
      lock.acquire();
    }

    @WriteTransaction
    public void abort() throws IOException {
      assertEquals(1, mapper.advanceSessionVersion(1, version(1), true));
      outbox.role(0);
      throw new IOException("checked");
    }

    @WriteTransaction(replayable = true)
    public Void swap(long first, long second, AtomicInteger attempts, CyclicBarrier barrier) throws Exception {
      int attempt = attempts.incrementAndGet();
      lockAndAdvance(first);
      if (attempt == 1) barrier.await(5, TimeUnit.SECONDS);
      lockAndAdvance(second);
      return null;
    }

    private void lockAndAdvance(long id) {
      // 死锁受害者可能在另一方提交前重试。锁定后读取最新值，避免把版本冲突混入死锁测试。
      long current = sql.selectOne("probe.lockVersion", id);
      assertEquals(1, mapper.advanceSessionVersion(id, current, true));
    }
  }
}
