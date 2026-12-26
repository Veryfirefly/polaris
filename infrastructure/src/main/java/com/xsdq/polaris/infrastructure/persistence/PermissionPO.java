package com.xsdq.polaris.infrastructure.persistence;

import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("sys_permission")
public class PermissionPO {

  @TableLogic(value = "null", delval = "CURRENT_TIMESTAMP(6)")
  private LocalDateTime deletedAt;
  private Long deletedBy;
  private Boolean builtin;
  @TableId
  private Long id;
  private String name;
  private String code;
  private Short status;
  private String description;
  private LocalDateTime createTime;
  private LocalDateTime updateTime;

}
