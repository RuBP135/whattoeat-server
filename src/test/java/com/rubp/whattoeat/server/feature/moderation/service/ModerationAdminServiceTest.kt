package com.rubp.whattoeat.server.feature.moderation.service

import com.rubp.whattoeat.server.feature.account.data.AccountEntry
import com.rubp.whattoeat.server.feature.account.data.AccountRepository
import com.rubp.whattoeat.server.feature.audit.service.AdminAuditService
import com.rubp.whattoeat.server.feature.moderation.data.ModerationEntry
import com.rubp.whattoeat.server.feature.moderation.data.ModerationRepository
import com.rubp.whattoeat.server.feature.moderation.domain.ModerationOperation
import com.rubp.whattoeat.server.feature.moderation.domain.ModerationResourceType
import com.rubp.whattoeat.server.feature.moderation.domain.ModerationStatus
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.mockito.Mockito.mock
import org.mockito.Mockito.verify
import org.mockito.Mockito.verifyNoMoreInteractions
import org.mockito.Mockito.`when`
import tools.jackson.databind.json.JsonMapper
import java.time.Clock
import java.time.Instant

class ModerationAdminServiceTest {

    private val repository = mock(ModerationRepository::class.java)
    private val service = ModerationAdminService(
        repository,
        mock(AccountRepository::class.java),
        mock(AdminAuditService::class.java),
        JsonMapper.builder().build(),
        Clock.systemUTC(),
        emptyList()
    )

    @Test
    fun listModerations_shouldReturnFilteredPageAndTotal() {
        val status = ModerationStatus.PENDING
        val resourceType = ModerationResourceType.DISH
        val submitter = mock(AccountEntry::class.java)
        `when`(submitter.id).thenReturn(123L)
        val entry = ModerationEntry(
            id = 7L,
            status = status,
            operation = ModerationOperation.CREATE,
            resourceType = resourceType,
            payload = """{"name":"东坡肉","stallId":12}""",
            submitter = submitter,
            createdAt = Instant.EPOCH
        )
        `when`(repository.countAll(status, resourceType)).thenReturn(21L)
        `when`(repository.findPage(status, resourceType, 20, 20)).thenReturn(listOf(entry))

        val result = service.listModerations(status, resourceType, 1, 20)

        assertEquals(1, result.page)
        assertEquals(20, result.size)
        assertEquals(21L, result.total)
        assertEquals(2, result.totalPages)
        assertEquals(7L, result.items.single().id)
    }

    @Test
    fun listModerations_shouldSkipFetchingItemsPastLastPage() {
        `when`(repository.countAll(null, null)).thenReturn(20L)

        val result = service.listModerations(null, null, 1, 20)

        assertTrue(result.items.isEmpty())
        assertEquals(20L, result.total)
        verify(repository).countAll(null, null)
        verifyNoMoreInteractions(repository)
    }
}
