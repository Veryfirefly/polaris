package com.xsdq.verification;

import static org.junit.Assert.*;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.xsdq.polaris.application.audit.capture.AuditFacts;
import com.xsdq.polaris.application.audit.event.AuditEvent;
import com.xsdq.polaris.application.audit.query.AuditQuery;
import com.xsdq.polaris.application.audit.service.AuditQueryAppService;
import com.xsdq.polaris.application.identity.command.permission.SavePermissionCommand;
import com.xsdq.polaris.application.identity.command.role.AssignRolePermissionsCommand;
import com.xsdq.polaris.application.identity.command.role.CreateRoleCommand;
import com.xsdq.polaris.application.identity.command.user.ChangeUserStatusCommand;
import com.xsdq.polaris.application.identity.command.user.CreateUserCommand;
import com.xsdq.polaris.application.identity.service.PermissionManagementAppService;
import com.xsdq.polaris.application.identity.service.RoleAppService;
import com.xsdq.polaris.application.identity.service.SessionAppService;
import com.xsdq.polaris.application.identity.service.UserAppService;
import com.xsdq.polaris.application.transaction.WriteTransaction;
import com.xsdq.polaris.common.errors.BizException;
import com.xsdq.polaris.domain.identity.model.permission.PermissionId;
import com.xsdq.polaris.domain.identity.model.role.RoleId;
import com.xsdq.polaris.domain.identity.repository.PermissionRepository;
import com.xsdq.polaris.domain.identity.repository.RoleRepository;
import com.xsdq.polaris.infrastructure.cache.RoleCache;
import com.xsdq.polaris.infrastructure.cache.UserDetailsCache;
import com.xsdq.polaris.infrastructure.mapper.AuditTaskMapper;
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
import org.apache.ibatis.session.SqlSession;
import org.junit.AfterClass;
import org.junit.BeforeClass;
import org.junit.Test;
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

/** 仅手工运行，使用隔离实例和 dev/migrations/README.md 中的合成数据。 */
public class TransactionProductionIT {
  private static ConfigurableApplicationContext context;
  private static UserMapper users;
  private static Probe probe;

  @BeforeClass
  public static void start() {
    context = IsolatedApplication.start(Probe.class);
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
  public void loginExplainsRestrictionsOnlyAfterVerifyingThePassword() throws Exception {
    asAdmin();
    try (var client = HttpClient.newHttpClient()) {
      var users = context.getBean(UserAppService.class);
      var roles = context.getBean(RoleAppService.class);
      var sql = context.getBean(SqlSession.class);
      String name = "lg" + UUID.randomUUID().toString().substring(0, 8);
      String password = "Test5!" + UUID.randomUUID().toString().substring(0, 8);
      long roleId = roles.createRole(new CreateRoleCommand(name, name, "Login")).roleId();
      long userId = users.createUser(new CreateUserCommand(name, password, "Login", null, null, null,
          Set.of(roleId))).userId();
      String api = "http://127.0.0.1:" + context.getEnvironment().getRequiredProperty("local.server.port") + "/api";
      var mapper = context.getBean(ObjectMapper.class);
      String valid = mapper.writeValueAsString(Map.of("account", name, "password", password));
      String wrong = mapper.writeValueAsString(Map.of("account", name, "password", "wrong"));
      long query = sql.selectOne("probe.auditQueryPermission");
      roles.assignPermissions(roleId, new AssignRolePermissionsCommand(Set.of(query)));
      roles.changeStatus(roleId, (short) 0);
      long initial = version(userId);
      assertLoginFailure(client, api, valid, 403, "NO_ENABLED_ROLE", "当前账号没有已启用的角色，请联系管理员");
      assertLoginFailure(client, api, wrong, 401, "INVALID_PASSWORD", "用户名或密码错误");

      users.changeStatus(userId, new ChangeUserStatusCommand((short) 0));
      assertLoginFailure(client, api, valid, 403, "ACCOUNT_FROZEN", "当前账号已被冻结，请联系管理员");
      assertLoginFailure(client, api, wrong, 401, "INVALID_PASSWORD", "用户名或密码错误");
      users.changeStatus(userId, new ChangeUserStatusCommand((short) 1));
      assertEquals(initial + 1, version(userId));

      roles.changeStatus(roleId, (short) 1);
      roles.assignPermissions(roleId, new AssignRolePermissionsCommand(Set.of()));
      assertLoginFailure(client, api, valid, 403, "NO_PERMISSION", "当前账号的角色没有有效权限，请联系管理员");
      assertLoginFailure(client, api, wrong, 401, "INVALID_PASSWORD", "用户名或密码错误");
      roles.assignPermissions(roleId, new AssignRolePermissionsCommand(Set.of(query)));
      assertEquals(200, call(client, api, "POST", "/auth/login", null, valid).statusCode());

      roles.deleteRole(roleId);
      long before = version(userId);
      assertLoginFailure(client, api, valid, 403, "NO_ROLE", "当前账号未分配角色，请联系管理员");
      assertLoginFailure(client, api, wrong, 401, "INVALID_PASSWORD", "用户名或密码错误");
      assertEquals(before, version(userId));
    } finally {
      SecurityContextHolder.clearContext();
    }
  }

  private static void assertLoginFailure(HttpClient client, String api, String credentials,
                                         int status, String reason, String message) throws Exception {
    var response = call(client, api, "POST", "/auth/login", null, credentials);
    assertEquals(reason, status, response.statusCode());
    var body = context.getBean(ObjectMapper.class).readTree(response.body());
    assertEquals(status == 403 ? 40003 : 40005, body.path("code").asInt());
    assertEquals(message, body.path("message").asText());
    assertFalse(body.hasNonNull("data"));
    var sql = context.getBean(SqlSession.class);
    String request = trace(response);
    await(() -> (int) sql.selectOne("probe.loginCount", request) > 0);
    assertEquals(1, (int) sql.selectOne("probe.loginCount", request));
    assertEquals("LOGIN_FAILURE", sql.selectOne("probe.sessionEvent", request));
    assertEquals(reason, sql.selectOne("probe.loginFailureReason", request));
  }

  @Test
  public void auditRecordsFinalOutcomesAndHonorsDetailGrants() throws Exception {
    asAdmin();
    try (var client = HttpClient.newHttpClient()) {
      var users = context.getBean(UserAppService.class);
      var mapper = context.getBean(ObjectMapper.class);
      var sql = context.getBean(SqlSession.class);
      String name = "au" + UUID.randomUUID().toString().substring(0, 8);
      String password = "Test5!" + UUID.randomUUID().toString().substring(0, 8);
      var user = users.createUser(new CreateUserCommand(name, password, "Audit", null, null, null,
          users.retrieveUser(1).roleIds()));
      String api = "http://127.0.0.1:" + context.getEnvironment().getRequiredProperty("local.server.port") + "/api";
      var wrong = call(client, api, "POST", "/auth/login", null,
          mapper.writeValueAsString(Map.of("account", name, "password", "wrong")));
      var unknown = call(client, api, "POST", "/auth/login", null,
          mapper.writeValueAsString(Map.of("account", "x" + name, "password", "wrong")));
      assertEquals(401, wrong.statusCode());
      assertEquals(wrong.body(), unknown.body());
      var malformed = call(client, api, "POST", "/auth/login", null,
          mapper.writeValueAsString(Map.of("account", "x", "password", "wrong")));
      assertEquals(401, malformed.statusCode());
      assertEquals(wrong.body(), malformed.body());
      String credentials = mapper.writeValueAsString(Map.of("account", name, "password", password));
      var first = call(client, api, "POST", "/auth/login", null, credentials);
      assertEquals(200, first.statusCode());
      var login = call(client, api, "POST", "/auth/login", null, credentials);
      String token = "Bearer " + mapper.readTree(login.body()).at("/data/access_token").asText();
      await(() -> (int) sql.selectOne("probe.loginCount", trace(login)) == 2);
      await(() -> (int) sql.selectOne("probe.loginCount", trace(wrong)) == 1);
      var history = call(client, api, "GET", "/system/audit/logins?requestId=" + trace(wrong), token, null);
      assertEquals(history.body(), 200, history.statusCode());
      var row = mapper.readTree(history.body()).at("/data/records/0");
      assertAuditRow(row, true, false);
      assertEquals("LOGIN_FAILURE", row.path("eventType").asText());
      assertFalse(row.has("failureReason"));
      var details = call(client, api, "GET", "/system/audit/logins/" + row.path("id").asLong(), token, null);
      assertEquals(details.body(), 200, details.statusCode());
      var detail = mapper.readTree(details.body()).path("data");
      assertAuditRow(detail, true, true);
      assertEquals("INVALID_PASSWORD", detail.path("failureReason").asText());
      assertEquals("8.8.8.8", detail.path("ipAddr").asText());
      assertEquals("DESKTOP", detail.path("deviceType").asText());
      if (System.getenv("POLARIS_TEST_XDB") != null) assertTrue(detail.hasNonNull("country"));
      assertEquals(user.userId(), detail.path("userId").asLong());

      var created = call(client, api, "POST", "/system/roles", token,
          mapper.writeValueAsString(Map.of("name", name, "entity", name, "description", "Audit")));
      assertEquals(created.body(), 200, created.statusCode());
      long roleId = mapper.readTree(created.body()).at("/data/roleId").asLong();
      var update = call(client, api, "PUT", "/system/roles/" + roleId, token,
          mapper.writeValueAsString(Map.of("name", "New" + name, "description", "Audit")));
      assertEquals(update.body(), 200, update.statusCode());
      var invalid = call(client, api, "POST", "/system/roles", token, "{");
      assertEquals(400, invalid.statusCode());
      var rejected = call(client, api, "POST", "/system/users", token,
          mapper.writeValueAsString(Map.of("account", name, "password", password,
              "contact", "13812345678", "nickname", "Test", "roleIds", users.retrieveUser(1).roleIds())));
      assertEquals(400, rejected.statusCode());
      await(() -> (int) sql.selectOne("probe.operationCount", trace(rejected)) == 1);
      await(() -> (int) sql.selectOne("probe.operationCount", trace(invalid)) == 1);
      await(() -> (int) sql.selectOne("probe.operationCount", trace(update)) == 1);
      var operations = call(client, api, "GET", "/system/audit/operations?requestId=" + trace(update), token, null);
      assertEquals(operations.body(), 200, operations.statusCode());
      var operation = mapper.readTree(operations.body()).at("/data/records/0");
      assertAuditRow(operation, false, false);
      assertEquals("修改角色", operation.path("operationName").asText());
      assertFalse(operation.has("parameter"));
      String path = "/system/audit/operations/" + operation.path("id").asLong();
      var changes = call(client, api, "GET", path, token, null);
      assertEquals(changes.body(), 200, changes.statusCode());
      assertAuditRow(mapper.readTree(changes.body()).path("data"), false, true);
      var delta = mapper.readTree(mapper.readTree(changes.body()).at("/data/changes").asText());
      assertEquals(1, delta.size());
      assertEquals("name", delta.path(0).path("field").asText());
      assertEquals(name, delta.path(0).path("before").asText());
      assertEquals("New" + name, delta.path(0).path("after").asText());
      String masked = sql.selectOne("probe.requestPayload", trace(rejected));
      assertFalse(masked.contains(password));
      assertFalse(masked.contains("13812345678"));
      assertTrue(masked.contains("***"));
      assertEquals("VALIDATION_FAILURE", sql.selectOne("probe.outcome", trace(invalid)));
      assertEquals(0, (int) sql.selectOne("probe.operationCount", trace(operations)));
      assertEquals(0, (int) sql.selectOne("probe.operationCount", trace(login)));
      checkAuditFiltersAndLegacyData(client, api, token, name, trace(wrong));

      long query = sql.selectOne("probe.auditQueryPermission");
      var role = context.getBean(RoleAppService.class);
      role.assignPermissions(roleId, new AssignRolePermissionsCommand(Set.of(query)));
      var reader = users.createUser(new CreateUserCommand("r" + name, password, "Reader", null, null, null, Set.of(roleId)));
      var signIn = call(client, api, "POST", "/auth/login", null,
          mapper.writeValueAsString(Map.of("account", "r" + name, "password", password)));
      String limited = "Bearer " + mapper.readTree(signIn.body()).at("/data/access_token").asText();
      var page = call(client, api, "GET", "/system/audit/operations?size=2", limited, null);
      assertEquals(page.body(), 200, page.statusCode());
      assertEquals(403, call(client, api, "GET", "/system/audit/logins", limited, null).statusCode());
      String loginPath = "/system/audit/logins/" + row.path("id").asLong();
      assertEquals(403, call(client, api, "GET", loginPath, limited, null).statusCode());
      var denied = call(client, api, "GET", path, limited, null);
      assertEquals(403, denied.statusCode());
      await(() -> (int) sql.selectOne("probe.operationCount", trace(denied)) == 1);
      assertEquals("ACCESS_DENIED", sql.selectOne("probe.outcome", trace(denied)));
      long loginQuery = sql.selectOne("probe.loginQueryPermission");
      role.assignPermissions(roleId, new AssignRolePermissionsCommand(Set.of(loginQuery)));
      var refresh = call(client, api, "POST", "/auth/login", null,
          mapper.writeValueAsString(Map.of("account", "r" + name, "password", password)));
      String loginOnly = "Bearer " + mapper.readTree(refresh.body()).at("/data/access_token").asText();
      assertEquals(200, call(client, api, "GET", "/system/audit/logins", loginOnly, null).statusCode());
      assertEquals(403, call(client, api, "GET", loginPath, loginOnly, null).statusCode());
      assertEquals(403, call(client, api, "GET", "/system/audit/operations", loginOnly, null).statusCode());
      var deletion = call(client, api, "DELETE", "/system/users/" + reader.userId(), token, null);
      assertEquals(deletion.body(), 200, deletion.statusCode());
      await(() -> (int) sql.selectOne("probe.loginCount", trace(deletion)) == 1);
      await(() -> (int) sql.selectOne("probe.operationCount", trace(deletion)) == 1);
      assertEquals("FORCED_LOGOUT", sql.selectOne("probe.sessionEvent", trace(deletion)));
      assertEquals(0, (int) sql.selectOne("probe.doneWithPayload"));
    } finally {
      SecurityContextHolder.clearContext();
    }
  }

  // 固定原四个 HTTP 响应的 JSON 形状，独立于 DTO 和 MyBatis 的实现。
  private static void assertAuditRow(JsonNode row, boolean login, boolean detail) {
    var fields = new java.util.HashSet<>(Set.of("id", "createTime", "requestId", "account", "nickname",
        "eventType", "operationName", "reqMethod", "ipAddr", "country", "province", "city", "result"));
    if (detail) fields.addAll(Set.of("eventId", "userId", "operatorId", "failureReason", "userAgent",
        "deviceType", "os", "osVersion", "platform", "browser", "browserVersion", "engine",
        "engineVersion", "district", "isp", "targetId", "url", "permissionCode", "parameter",
        "response", "changes", "sessionState"));
    assertEquals(fields.size(), row.size());
    for (String key : fields) {
      assertTrue(key, row.has(key));
      if (row.get(key).isNull()) continue;
      if (Set.of("id", "userId", "operatorId", "targetId").contains(key)) {
        assertTrue(key, row.get(key).isIntegralNumber());
      } else {
        assertTrue(key, row.get(key).isTextual());
      }
    }
    if (login) {
      for (String field : List.of("nickname", "operationName", "reqMethod")) assertTrue(row.get(field).isNull());
      if (detail) {
        for (String field : List.of("targetId", "url", "permissionCode", "parameter", "response", "changes",
            "sessionState")) assertTrue(row.get(field).isNull());
      }
    } else {
      assertTrue(row.get("eventType").isNull());
    }
  }

  private static void checkAuditFiltersAndLegacyData(HttpClient client, String api, String token,
                                                      String account, String request) throws Exception {
    var json = context.getBean(ObjectMapper.class);
    var sql = context.getBean(SqlSession.class);
    String id = UUID.randomUUID().toString();
    sql.insert("probe.legacyOperation", id);
    String url = "/system/audit/operations?keyword=旧昵称&operationName=历史&start=2025-07-12"
        + "&end=2025-07-12&result=SUCCESS&ip=127.0.0.1&requestId=" + id + "&size=1";
    var page = json.readTree(call(client, api, "GET", url, token, null).body()).path("data");
    assertEquals(4, page.size());
    assertEquals(1, page.get("page").asInt());
    assertEquals(1, page.get("size").asInt());
    assertEquals(1, page.get("total").asInt());
    var item = page.at("/records/0");
    assertEquals("旧昵称", item.get("nickname").asText());
    var next = json.readTree(call(client, api, "GET", url + "&page=2", token, null).body()).path("data");
    assertEquals(0, next.get("records").size());
    assertEquals(1, next.get("total").asInt());
    var legacy = call(client, api, "GET", "/system/audit/operations/" + item.get("id").asLong(), token, null);
    var detail = json.readTree(legacy.body()).path("data");
    assertEquals("/old", detail.get("url").asText());
    assertTrue(detail.get("parameter").isNull());
    assertTrue(detail.get("response").isNull());
    String filter = "/system/audit/logins?requestId=" + request + "&keyword=" + account
        + "&ip=8.8.8.8&result=FAILURE&eventType=";
    for (String type : List.of("LOGIN_FAILURE", "LOGIN_SUCCESS")) {
      var result = call(client, api, "GET", filter + type, token, null);
      var data = json.readTree(result.body()).path("data");
      assertEquals(type.equals("LOGIN_FAILURE") ? 1 : 0, data.get("total").asInt());
      assertEquals(data.get("total").asInt(), data.get("records").size());
    }
  }

  private static String trace(HttpResponse<?> response) {
    return response.headers().firstValue("X-Request-Id").orElseThrow();
  }

  private static HttpResponse<String> call(HttpClient client, String api, String method, String path,
                                           String token, String body) throws Exception {
    var request = HttpRequest.newBuilder(URI.create(api + path)).header("Content-Type", "application/json")
        .header("X-Forwarded-For", "8.8.8.8")
        .header("User-Agent", "Mozilla/5.0 (Windows NT 10.0; Win64; x64) Chrome/142.0.0.0");
    if (token != null) request.header("Authorization", token);
    return client.send(request.method(method, body == null ? HttpRequest.BodyPublishers.noBody()
        : HttpRequest.BodyPublishers.ofString(body)).build(), HttpResponse.BodyHandlers.ofString());
  }

  private static AuditEvent assertPayloadRoundTrip(ObjectMapper json, String payload) throws IOException {
    var event = json.readValue(payload, AuditEvent.class);
    // 比较入库 JSON。统一从实际字节解析数字，避免把同一个 ID 的 IntNode 与 LongNode 当作协议差异。
    assertEquals(json.readTree(payload), json.readTree(json.writeValueAsBytes(event)));
    return event;
  }

  @Test
  public void legacyOperationTaskKeepsItsFlatPayloadAndBusinessFields() throws Exception {
    var json = context.getBean(ObjectMapper.class);
    var tasks = context.getBean(AuditTaskMapper.class);
    var sql = context.getBean(SqlSession.class);
    String id = UUID.randomUUID().toString();
    String request = UUID.randomUUID().toString();
    String payload = """
        {"eventId":"%s","requestId":"%s","createTime":"2025-07-12T14:00:00.123456","operatorId":1,
        "userId":1,"account":"testadmin","nickname":"测试","ipAddr":"127.0.0.1","userAgent":"agent",
        "result":"SUCCESS","failureReason":null,"eventType":null,"targetId":42,"operationName":"修改商品",
        "permissionCode":"biz:product:edit","reqMethod":"PUT","url":"/products/42",
        "parameter":"{}","response":"HTTP 200","changes":"[]","sessionState":"UNKNOWN"}
        """.formatted(id, request);
    assertPayloadRoundTrip(json, payload);
    tasks.enqueue(id, payload);
    await(() -> "DONE:0:0".equals(sql.selectOne("probe.auditState", id)));
    var service = context.getBean(AuditQueryAppService.class);
    var filter = new AuditQuery(1, 10, null, null, null, null, null, request, null, null);
    var result = service.listOperationLogs(filter);
    assertEquals(1, result.total());
    var detail = service.getOperationLog(result.records().getFirst().id());
    assertEquals(id, detail.eventId());
    assertEquals(Long.valueOf(42L), detail.targetId());
    assertEquals("测试", detail.nickname());
    assertEquals("biz:product:edit", detail.permissionCode());
    assertEquals("[]", detail.changes());
    assertEquals("UNKNOWN", detail.sessionState());
    assertEquals(0, service.listLoginLogs(filter).total());
  }

  @Test
  public void auditRecoveryKeepsFailedPayloadAndPurgesOnlyExpiredCompletions() throws Exception {
    var sql = context.getBean(SqlSession.class);
    String id = UUID.randomUUID().toString();
    String request = UUID.randomUUID().toString();
    var mapper = context.getBean(AuditTaskMapper.class);
    mapper.enqueue(id, "{}");
    await(() -> "PENDING:1:1".equals(sql.selectOne("probe.auditState", id)));
    sql.update("probe.expireAudit", id);
    await(() -> "FAILED:8:1".equals(sql.selectOne("probe.auditState", id)));
    mapper.purge();
    assertEquals("FAILED:8:1", sql.selectOne("probe.auditState", id));
    // 旧版任务使用原始 JSON，不通过当前版本的构造器生成测试输入。
    String payload = """
        {"eventId":"%s","requestId":"%s","createTime":"2025-07-12T14:00:00","operatorId":null,
        "userId":null,"account":"unknown","nickname":"Test","ipAddr":"127.0.0.1","userAgent":null,
        "result":"FAILURE","failureReason":"ACCOUNT_NOT_FOUND","eventType":"LOGIN_FAILURE",
        "targetId":null,"operationName":null,"permissionCode":null,"reqMethod":null,"url":null,
        "parameter":null,"response":null,"changes":null,"sessionState":null}
        """.formatted(id, request);
    var json = context.getBean(ObjectMapper.class);
    var event = assertPayloadRoundTrip(json, payload);
    sql.update("probe.correctAudit", Map.of("id", id, "payload", payload));
    await(() -> "DONE:0:0".equals(sql.selectOne("probe.auditState", id)));
    assertEquals(0, mapper.claim(id, UUID.randomUUID().toString()));
    assertEquals(1, (int) sql.selectOne("probe.loginCount", request));
    mapper.purge();
    assertEquals("DONE:0:0", sql.selectOne("probe.auditState", id));
    sql.update("probe.ageDone", id);
    mapper.purge();
    assertNull(sql.selectOne("probe.auditState", id));
    assertEquals(1, (int) sql.selectOne("probe.loginCount", request));
    mapper.enqueue(id, context.getBean(ObjectMapper.class).writeValueAsString(event));
    await(() -> "DONE:0:0".equals(sql.selectOne("probe.auditState", id)));
    assertEquals(1, (int) sql.selectOne("probe.loginCount", request));
  }

  @Test
  public void grantAndBothInvalidationsFollowTheOuterCommit() throws Exception {
    asAdmin();
    try {
      var service = context.getBean(PermissionManagementAppService.class);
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
      try (var facts = AuditFacts.open()) {
        service.changeStatus(2, new ChangeUserStatusCommand((short) 0));
        assertEquals("UNKNOWN", facts.sessionState());
        assertTrue(facts.sessions().isEmpty());
      }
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
