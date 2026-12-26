package com.xsdq.polaris.infrastructure.persistence;

import com.baomidou.mybatisplus.annotation.TableLogic;
import java.time.LocalDateTime;
import java.util.Set;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

/**
 * @author XiaoYu
 * @since 2025/12/23 16:51
 */
@Data
@TableName("sys_role")
public class RolePO {

  @TableLogic(value = "null", delval = "CURRENT_TIMESTAMP(6)")
  private LocalDateTime deletedAt;
  private Long deletedBy;
  private Boolean systemAdmin;
  @TableId private Long id;
  private String name;
  private String entity;
  private String description;
  private Short status;
  private Long tenantId;
  private Long createBy;
  private LocalDateTime createTime;
  private Long updateBy;
  private LocalDateTime updateTime;

}
