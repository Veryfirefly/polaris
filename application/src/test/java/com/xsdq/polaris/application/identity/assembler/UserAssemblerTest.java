package com.xsdq.polaris.application.identity.assembler;

import static org.junit.Assert.*;

import com.xsdq.polaris.application.identity.policy.LoginRestriction;
import com.xsdq.polaris.domain.identity.model.role.RoleId;
import com.xsdq.polaris.domain.identity.model.user.*;

import org.junit.Test;

import java.time.LocalDateTime;
import java.util.Map;
import java.util.Set;

public class UserAssemblerTest {
    @Test
    public void authenticationAndManagementKeepSeparateViewsOfTheSameUser() {
        var user =
                User.create(
                        UserId.of(10),
                        "店员",
                        Account.of("sample01"),
                        Password.of("test-only"),
                        null,
                        Set.of(RoleId.of(8)),
                        UserStatus.NORMAL,
                        LocalDateTime.of(2026, 1, 1, 12, 0));
        var auth = UserAssembler.toAuthDTO(user, Set.of(), LoginRestriction.NO_ENABLED_ROLE);
        assertEquals(LoginRestriction.NO_ENABLED_ROLE, auth.loginRestriction());
        assertEquals(user.getPassword().encodedValue(), auth.password());
        assertNull(auth.email());

        var record = UserAssembler.toRecordDTO(user, 10, Map.of(), false);
        assertEquals(Set.of(8L), record.roleIds());
        assertTrue(record.roleNames().isEmpty());
        assertFalse(record.manageable());
        assertNull(record.email());
    }
}
