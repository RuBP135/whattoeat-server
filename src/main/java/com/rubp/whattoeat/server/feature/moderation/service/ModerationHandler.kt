package com.rubp.whattoeat.server.feature.moderation.service

import com.rubp.whattoeat.server.feature.moderation.domain.ModerationOperation
import com.rubp.whattoeat.server.feature.moderation.domain.ModerationResourceType
import tools.jackson.databind.json.JsonMapper

abstract class ModerationHandler(
    protected val jsonMapper: JsonMapper
) {

    abstract val resourceType: ModerationResourceType

    abstract fun apply(operation: ModerationOperation, resourceId: Long?, payloadJson: String): Long
}