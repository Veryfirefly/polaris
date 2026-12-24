package com.xsdq.polaris.application.command;

public record CreateRoleCommand(
		String name,
		String entity,
		String description) {
}
