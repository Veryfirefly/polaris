package com.xsdq.polaris.domain.identity.model.resource;

public enum ResourceStatus {
	DISABLED((short) 0),
	ENABLED((short) 1);

	private final short value;

	ResourceStatus(short value) {
		this.value = value;
	}

	public short getValue() {
		return value;
	}
}
