package com.xsdq.polaris;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * Polaris 应用入口(组合根): console 模块承担接口层, 同时作为可运行应用的装配入口.
 *
 * @author XiaoYu
 * @since 2026/12/2 23:40
 */
@SpringBootApplication
public class PolarisApplication {

	public static void main(String[] args) {
		SpringApplication.run(PolarisApplication.class, args);
	}
}
