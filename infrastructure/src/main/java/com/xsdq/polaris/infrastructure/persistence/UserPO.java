package com.xsdq.polaris.infrastructure.persistence;

import com.baomidou.mybatisplus.annotation.FieldStrategy;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableLogic;
import java.time.LocalDateTime;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

@Data
@TableName("sys_user")
public class UserPO {

  @TableLogic(value = "null", delval = "CURRENT_TIMESTAMP(6)")
  private LocalDateTime deletedAt;
  private Long deletedBy;
  @TableField(insertStrategy = FieldStrategy.NEVER, updateStrategy = FieldStrategy.NEVER)
  private long sessionVersion;
  @TableId
  private Long id;
  private String account;
  private String password;
  private String nickname;
  private Short status;
  private String email;
  private String phone;
  private String address;
  private String avatarPath;
  private Long createBy;
  private LocalDateTime createTime;
  private Long updateBy;
  private LocalDateTime updateTime;

}
