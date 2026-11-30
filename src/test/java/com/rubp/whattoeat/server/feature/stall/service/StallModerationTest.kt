package com.rubp.whattoeat.server.feature.stall.service

import com.rubp.whattoeat.server.feature.account.data.AccountEntry
import com.rubp.whattoeat.server.feature.account.data.AccountRepository
import com.rubp.whattoeat.server.feature.audit.domain.AuditOperation
import com.rubp.whattoeat.server.feature.audit.domain.AuditResourceType
import com.rubp.whattoeat.server.feature.audit.service.AdminAuditService
import com.rubp.whattoeat.server.feature.location.data.LocationEntry
import com.rubp.whattoeat.server.feature.location.service.LocationService
import com.rubp.whattoeat.server.feature.moderation.data.ModerationEntry
import com.rubp.whattoeat.server.feature.moderation.data.ModerationRepository
import com.rubp.whattoeat.server.feature.moderation.domain.ModerationOperation
import com.rubp.whattoeat.server.feature.moderation.domain.ModerationResourceType
import com.rubp.whattoeat.server.feature.moderation.domain.ModerationStatus
import com.rubp.whattoeat.server.feature.moderation.service.ModerationAdminService
import com.rubp.whattoeat.server.feature.moderation.service.ModerationService
import com.rubp.whattoeat.server.feature.stall.data.StallCategoryRepository
import com.rubp.whattoeat.server.feature.stall.data.StallEntry
import com.rubp.whattoeat.server.feature.stall.data.StallRepository
import com.rubp.whattoeat.server.feature.stall.model.CreateStallRequest
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertSame
import org.junit.jupiter.api.Test
import org.mockito.ArgumentCaptor
import org.mockito.ArgumentMatchers.any
import org.mockito.Mockito.mock
import org.mockito.Mockito.verify
import org.mockito.Mockito.verifyNoInteractions
import org.mockito.Mockito.`when`
import tools.jackson.databind.json.JsonMapper
import java.time.Clock

class StallModerationTest {
    @Test
    fun approveModeration_shouldCreateInactiveStallOnlyAfterApproval() {
        val stalls = mock(StallRepository::class.java)
        val locationService = mock(LocationService::class.java)
        val accounts = mock(AccountRepository::class.java)
        val moderations = mock(ModerationRepository::class.java)
        val audit = mock(AdminAuditService::class.java)
        val mapper = JsonMapper.builder().findAndAddModules().build()
        val clock = Clock.systemUTC()
        val moderationService = ModerationService(moderations, accounts, mapper, clock)
        val service = StallService(stalls, mock(StallCategoryRepository::class.java), locationService, moderationService)
        val handler = StallModerationHandler(service, mapper)
        val adminService = ModerationAdminService(moderations, accounts, audit, mapper, clock, listOf(handler))

        val submitter = mock(AccountEntry::class.java)
        val moderator = mock(AccountEntry::class.java)
        val location = mock(LocationEntry::class.java)
        `when`(accounts.getReferenceById(10L)).thenReturn(submitter)
        `when`(accounts.getReferenceById(20L)).thenReturn(moderator)
        `when`(locationService.requireLocation(30L)).thenReturn(location)
        `when`(moderations.save(any(ModerationEntry::class.java))).thenAnswer {
            it.getArgument<ModerationEntry>(0).apply { id = 40L }
        }
        `when`(stalls.save(any(StallEntry::class.java))).thenAnswer {
            it.getArgument<StallEntry>(0).apply { id = 50L }
        }

        val response = service.submitStall(10L, CreateStallRequest(3, " Noodle Stall ", 30L))

        assertEquals(40L, response.id)
        assertEquals(ModerationStatus.PENDING, response.status)
        assertEquals(ModerationOperation.CREATE, response.operation)
        assertEquals(ModerationResourceType.STALL, response.resourceType)
        assertNull(response.resourceId)
        verifyNoInteractions(stalls, audit)

        val moderation = ArgumentCaptor.forClass(ModerationEntry::class.java)
        verify(moderations).save(moderation.capture())
        `when`(moderations.findByIdForUpdate(response.id)).thenReturn(moderation.value)

        adminService.approveModeration(20L, response.id)

        val stall = ArgumentCaptor.forClass(StallEntry::class.java)
        verify(stalls).save(stall.capture())
        assertEquals("Noodle Stall", stall.value.name)
        assertEquals(3, stall.value.slot)
        assertSame(location, stall.value.location)
        assertFalse(stall.value.active)
        assertEquals(ModerationStatus.APPROVED, moderation.value.status)
        assertEquals(50L, moderation.value.resourceId)
        assertSame(moderator, moderation.value.moderator)
        verify(audit).record(AuditOperation.APPROVE, AuditResourceType.STALL, 50L, "audit.moderation.approve", 40L)
    }
}
