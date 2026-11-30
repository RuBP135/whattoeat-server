package com.rubp.whattoeat.server.feature.dish.service;

import com.rubp.whattoeat.server.feature.dish.data.DishEntry;
import com.rubp.whattoeat.server.feature.dish.data.DishRepository;
import com.rubp.whattoeat.server.feature.dish.domain.DishModerationPayload;
import com.rubp.whattoeat.server.feature.dish.exception.DishAlreadyExistsException;
import com.rubp.whattoeat.server.feature.dish.model.DishRequest;
import com.rubp.whattoeat.server.feature.moderation.domain.ModerationOperation;
import com.rubp.whattoeat.server.feature.moderation.domain.ModerationResourceType;
import com.rubp.whattoeat.server.feature.moderation.domain.ModerationStatus;
import com.rubp.whattoeat.server.feature.moderation.model.ModerationResponse;
import com.rubp.whattoeat.server.feature.moderation.service.ModerationService;
import com.rubp.whattoeat.server.feature.stall.data.StallEntry;
import com.rubp.whattoeat.server.feature.stall.exception.StallNotFoundException;
import com.rubp.whattoeat.server.feature.stall.service.StallService;
import org.junit.jupiter.api.Test;
import org.mockito.InOrder;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

import java.time.Instant;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.verifyNoMoreInteractions;
import static org.mockito.Mockito.when;

public class DishServiceTest {

    private final DishRepository dishRepository = mock(DishRepository.class);
    private final StallService stallService = mock(StallService.class);
    private final ModerationService moderationService = mock(ModerationService.class);
    private final JsonMapper jsonMapper = JsonMapper.builder().findAndAddModules().build();
    private final DishService dishService = new DishService(dishRepository, stallService, moderationService);

    @Test
    public void submitDish_shouldValidateStallAndNameThenDelegateToModerationService() {
        long submitterId = 123L;
        long stallId = 12L;
        DishRequest request = new DishRequest("  红烧肉  ");
        DishModerationPayload expectedPayload = new DishModerationPayload("红烧肉", stallId);
        JsonNode payloadNode = jsonMapper.valueToTree(expectedPayload);
        ModerationResponse expected = new ModerationResponse(
                55L,
                ModerationStatus.PENDING,
                ModerationOperation.CREATE,
                ModerationResourceType.DISH,
                null,
                payloadNode,
                null,
                Instant.parse("2026-11-30T04:00:00Z"),
                null
        );

        when(stallService.requireActiveStall(stallId)).thenReturn(mock(StallEntry.class));
        when(dishRepository.existsByStallIdAndName(stallId, "红烧肉")).thenReturn(false);
        when(moderationService.submitModeration(
                submitterId,
                ModerationOperation.CREATE,
                ModerationResourceType.DISH,
                expectedPayload,
                null
        )).thenReturn(expected);

        ModerationResponse actual = dishService.submitDish(submitterId, stallId, request);

        assertSame(expected, actual);
        InOrder inOrder = inOrder(stallService, dishRepository, moderationService);
        inOrder.verify(stallService).requireActiveStall(stallId);
        inOrder.verify(dishRepository).existsByStallIdAndName(stallId, "红烧肉");
        inOrder.verify(moderationService).submitModeration(
                submitterId,
                ModerationOperation.CREATE,
                ModerationResourceType.DISH,
                expectedPayload,
                null
        );
        verifyNoMoreInteractions(stallService, dishRepository, moderationService);
    }

    @Test
    public void submitDish_shouldThrowWhenStallUnavailable() {
        when(stallService.requireActiveStall(12L)).thenThrow(new StallNotFoundException());

        assertThrows(
                StallNotFoundException.class,
                () -> dishService.submitDish(123L, 12L, new DishRequest("红烧肉"))
        );

        verify(stallService).requireActiveStall(12L);
        verifyNoInteractions(dishRepository, moderationService);
    }

    @Test
    public void submitDish_shouldThrowWhenDishNameAlreadyExists() {
        when(stallService.requireActiveStall(12L)).thenReturn(mock(StallEntry.class));
        when(dishRepository.existsByStallIdAndName(12L, "红烧肉")).thenReturn(true);

        assertThrows(
                DishAlreadyExistsException.class,
                () -> dishService.submitDish(123L, 12L, new DishRequest("红烧肉"))
        );

        verify(stallService).requireActiveStall(12L);
        verify(dishRepository).existsByStallIdAndName(12L, "红烧肉");
        verifyNoInteractions(moderationService);
    }

    @Test
    public void submitDishRename_shouldSubmitNewNameWithStallAndDishIds() {
        long dishId = 7L;
        long stallId = 12L;
        StallEntry stall = mock(StallEntry.class);
        when(stall.getId()).thenReturn(stallId);
        when(stall.getActive()).thenReturn(true);
        when(dishRepository.findById(dishId)).thenReturn(Optional.of(new DishEntry(dishId, "Mapo tofu", stall)));
        when(dishRepository.findIdByStallIdAndName(stallId, "Mapo Tofu")).thenReturn(dishId);

        dishService.submitDishRename(123L, dishId, new DishRequest("  Mapo Tofu  "));

        verify(moderationService).submitModeration(
                123L,
                ModerationOperation.UPDATE,
                ModerationResourceType.DISH,
                new DishModerationPayload("Mapo Tofu", stallId),
                dishId
        );
    }
}
