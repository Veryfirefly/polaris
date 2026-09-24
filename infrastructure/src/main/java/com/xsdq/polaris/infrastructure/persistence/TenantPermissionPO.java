package com.xsdq.polaris.infrastructure.persistence;

import java.time.LocalDateTime;

import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

/**
 *
 * @author XiaoYu
 * @since 2026/9/7 15:25
 */
@Data
@TableName("tenant_permission_relations")
public class TenantPermissionPO {

	private Long tenantId;
	private Long permissionId;
	private Short status;
	private Long createBy;
	private LocalDateTime createTime;
	private Long updateBy;
	private LocalDateTime updateTime;

}
