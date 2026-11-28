package com.rubp.whattoeat.server.feature.moderation.data

import com.rubp.whattoeat.server.feature.moderation.domain.ModerationResourceType
import com.rubp.whattoeat.server.feature.moderation.domain.ModerationStatus
import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.data.jpa.repository.Query
import org.springframework.data.repository.query.Param

interface ModerationRepository : JpaRepository<ModerationEntry, Long> {

    @Query(
        """
            select moderation
            from ModerationEntry moderation
            join fetch moderation.submitter
            left join fetch moderation.moderator
            where (:status is null or moderation.status = :status)
            and (:resourceType is null or moderation.resourceType = :resourceType)
            order by moderation.createdAt, moderation.id
        """
    )
    fun findAll(
        @Param("status") status: ModerationStatus?,
        @Param("resourceType") resourceType: ModerationResourceType?,
    ): List<ModerationEntry>

    @Query(
        """
            select moderation
            from ModerationEntry moderation
            where moderation.submitter.id = :submitterId
            order by moderation.createdAt desc, moderation.id desc
        """
    )
    fun findAll(
        @Param("submitterId") submitterId: Long,
    ): List<ModerationEntry>
}