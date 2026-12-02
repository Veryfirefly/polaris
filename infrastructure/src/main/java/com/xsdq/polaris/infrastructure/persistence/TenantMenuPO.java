package com.xsdq.polaris.infrastructure.persistence;

import java.time.LocalDateTime;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

/**
 *
 * @author XiaoYu
 * @since 2026/9/9 17:29
 */
@Data
@TableName("tenant_menu_relations")
public class TenantMenuPO {

	// 复合主键(tenant_id, menu_id): MyBatis-Plus 不支持多 @TableId,
	// 组合条件查询统一走 TenantMenuMapper 的 XML 语句.
	@TableId
	private Long tenantId;
	private Long menuId;
	private Short status;
	private Long createBy;
	private LocalDateTime createTime;
	private Long updateBy;
	private LocalDateTime updateTime;

}
