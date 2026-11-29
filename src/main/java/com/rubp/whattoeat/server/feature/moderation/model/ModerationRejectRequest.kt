package com.rubp.whattoeat.server.feature.moderation.model

import jakarta.validation.constraints.Size

class ModerationRejectRequest(
    reason: String? = null
) {
    @Size(max = 300) val reason: String? = reason?.trim()?.ifEmpty { null }
}
