# 校园场馆预约系统 ER 图

逻辑模型按业务分图。实线关系表示关联，字段级约束以 V1__campus_schema.sql 为准。图中使用英文表名，中文对照见数据库设计说明书。

## 1. 预约主链

```mermaid
erDiagram
    sys_user ||--o| booking_guard : "学生激活"
    booking_guard ||--o{ reservation : "申请"
    venue ||--o{ venue_resource : "包含"
    venue_resource ||--o{ resource_slot : "生成"
    resource_slot ||--o{ reservation : "历史订单"
    booking_policy ||--o{ reservation : "规则快照"
    reservation ||--o| active_booking : "有效占位"
    resource_slot ||--o| active_booking : "独占"
    reservation ||--o{ notification : "结果消息"
    reservation {
        bigint id PK
        bigint student_id FK
        bigint slot_id FK
        datetime starts_at
        string status
        int version_no
    }
    active_booking {
        bigint slot_id PK
        bigint reservation_id FK,UK
        bigint student_id
        datetime starts_at
    }
```

同一时段可有多笔历史记录，但有效占位最多一条。占位的学生、时段和时间通过复合外键继承订单。图中的时段到占位是逻辑关系。

## 2. 学生与管理员

```mermaid
erDiagram
    sys_user o|--o| student_profile : "绑定名单"
    student_profile ||--o{ account_code : "发放凭据"
    sys_user ||--o{ account_code : "签发"
    sys_user ||--o{ admin_grant : "专项授权"
    sys_user ||--o{ admin_venue : "管理范围"
    venue ||--o{ admin_venue : "分配管理员"
    sys_user o|--o{ audit_log : "执行操作"
    venue o|--o{ audit_log : "所属范围"
```

## 3. 开放与检修

```mermaid
erDiagram
    venue ||--o{ opening_rule : "周规则及例外"
    venue ||--o{ announcement : "公告"
    sys_user ||--o{ announcement : "发布"
    sys_user ||--o{ maintenance_preview : "预览"
    sys_user o|--o{ resource_slot : "锁定"
    booking_policy ||--o| policy_current : "当前版本"
```

预览内的资源与订单集合由 JSON 快照保存，确认时必须重新查库，不能仅凭预览修改订单。

## 4. 对话确认

```mermaid
erDiagram
    booking_guard ||--o{ assistant_context : "本人会话"
    assistant_context ||--o{ booking_draft : "生成卡片"
    resource_slot ||--o{ booking_draft : "候选时段"
    booking_policy ||--o{ booking_draft : "确认规则"
    booking_draft o|--o| reservation : "成功后回填"
```
