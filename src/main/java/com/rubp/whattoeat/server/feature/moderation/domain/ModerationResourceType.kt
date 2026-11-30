package com.rubp.whattoeat.server.feature.moderation.domain

import com.rubp.whattoeat.server.feature.audit.domain.AuditResourceType

enum class ModerationResourceType(
    val auditResourceType: AuditResourceType
) {
    DISH(AuditResourceType.DISH),
    STALL(AuditResourceType.STALL)
}
