package com.xsdq.polaris.domain.identity.model.resource;

public enum ResourceType {

	DIRECTORY((short) 0, true, false, true, false),
	MENU((short) 1, true, true, false, true),
	API((short) 2, false, false, false, false);

	private final short value;
	private final boolean hideSelf;
	private final boolean hidePageHeader;
	private final boolean hideChildrenInMenu;
	private final boolean cacheable;

	ResourceType(short value, boolean hideSelf, boolean hidePageHeader, boolean hideChildrenInMenu, boolean cacheable) {
		this.value = value;
		this.hideSelf = hideSelf;
		this.hidePageHeader = hidePageHeader;
		this.hideChildrenInMenu = hideChildrenInMenu;
		this.cacheable = cacheable;
	}

	public short value() {
		return value;
	}

	public boolean canHideSelf() {
		return hideSelf;
	}

	public boolean canHidePageHeader() {
		return hidePageHeader;
	}

	public boolean canHideChildrenInMenu() {
		return hideChildrenInMenu;
	}

	public boolean cacheable() {
		return cacheable;
	}

	public static ResourceType of(short val) {
		for (ResourceType resourceType : ResourceType.values()) {
			if (resourceType.value == val) {
				return resourceType;
			}
		}
		throw new IllegalStateException("未知的资源类型: " + val);
	}
}
