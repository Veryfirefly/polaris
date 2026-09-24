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

	@TableId
	private Long tenantId;
	@TableId
	private Long menuId;
	private Short status;
	private Long createBy;
	private LocalDateTime createTime;
	private Long updateBy;
	private LocalDateTime updateTime;

}
