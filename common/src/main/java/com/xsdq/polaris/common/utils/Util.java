package com.xsdq.polaris.common.utils;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 *
 * @author XiaoYu
 * @since 2026/9/4 12:10
 */
public final class Util {

	private Util() {
	}

	public static <T> Set<T> copyHashSetIfPresent(Set<T> set) {
		return (set == null || set.isEmpty()) ? new HashSet<>() : new HashSet<>(set);
	}

	public static <T> List<T> copyArrayListIfPresent(List<T> list) {
		return (list == null || list.isEmpty()) ? new ArrayList<>() : new ArrayList<>(list);
	}
}
