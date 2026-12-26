package com.xsdq.polaris.infrastructure.persistence;

import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * @author XiaoYu
 * @since 2025/12/23 16:55
 */
@Data
@TableName("sys_menu")
public class MenuPO {

  @TableLogic(value = "null", delval = "CURRENT_TIMESTAMP(6)")
  private LocalDateTime deletedAt;
  private Long deletedBy;
  private Boolean builtin;
  @TableId
  private Long id;
  private Long parentId;
  private String name;
  private String path;
  private String component;
  private String redirect;
  private Short type;
  private Integer sort;
  @TableField(value = "icon_path")
  private String iconPath;
  private String title;
  private Boolean cacheable;
  private Boolean hidden;
  @TableField(value = "hide_header")
  private Boolean hiddenHeader;
  @TableField(value = "hide_children_in_menu")
  private Boolean hiddenChildrenInMenu;
  private String target;
  private String remark;
  private String url;
  private String method;
  private Long permissionId;
  private LocalDateTime createTime;
  private LocalDateTime updateTime;

}
