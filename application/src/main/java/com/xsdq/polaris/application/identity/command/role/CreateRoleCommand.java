package com.xsdq.polaris.application.identity.command.role;

public record CreateRoleCommand(
		String name,
		String entity,
		String description) {
}
