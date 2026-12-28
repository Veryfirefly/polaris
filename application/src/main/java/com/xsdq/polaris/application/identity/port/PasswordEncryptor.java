package com.xsdq.polaris.application.identity.port;

/**
 * 密码加密端口: 应用层只依赖该抽象, 具体算法由基础设施层注入(当前为 BCrypt).
 *
 * <p>单实现场景下不引入适配器类, 由配置类注册方法引用即可.
 *
 * @author XiaoYu
 * @since 2026/12/5 22:10
 */
@FunctionalInterface
public interface PasswordEncryptor {

	/**
	 * 加密原始密码.
	 *
	 * @param rawPassword 原始密码
	 * @return 加密后的密码
	 */
	String encode(String rawPassword);
}
