package com.xsdq.polaris.common.utils;

import java.util.Objects;

/**
 *
 * @author XiaoYu
 * @since 2026/10/23 15:52
 */
public class ImmutablePair<K, V> {

	private final K left;
	private final V right;

	public ImmutablePair(K left, V right) {
		this.left = left;
		this.right = right;
	}

	public K left() {
		return left;
	}

	public V right() {
		return right;
	}

	@Override
	public boolean equals(Object o) {
		if (o == null || getClass() != o.getClass()) return false;
		ImmutablePair<?, ?> that = (ImmutablePair<?, ?>) o;
		return Objects.equals(left, that.left) && Objects.equals(right, that.right);
	}

	@Override
	public int hashCode() {
		return Objects.hash(left, right);
	}
}
