package com.xsdq.polaris.infrastructure.persistence;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("sys_tenant")
public class TenantPO {

  @TableId(type = IdType.ASSIGN_ID)
  private Long id;
  private String name;
  private String description;
  private Short status;
  private String logoPath;
  private String address;
  private String contactInfo;
  private LocalDateTime createTime;
  private LocalDateTime updateTime;

}
