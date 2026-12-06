package com.ciji.serenity.service.adapter;

import com.ciji.serenity.service.*;
import discord4j.core.event.domain.interaction.ChatInputInteractionEvent;
import discord4j.core.object.entity.Message;
import discord4j.core.spec.InteractionCallbackSpecDeferReplyMono;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.reactivestreams.Publisher;
import reactor.core.publisher.Mono;
import reactor.test.StepVerifier;

import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class SerenityEventAdapterTest {

    @Mock
    private CharacterSheetService characterSheetService;

    @Mock
    private RollProcessingService rollProcessingService;

    @Mock
    private CommandInfoService commandInfoService;

    @Mock
    private MessageSendingService messageSendingService;

    @Mock
    private EffectsService effectsService;

    @Mock
    private CacheRefreshService cacheRefreshService;

    @Mock
    private InventoryService inventoryService;

    @InjectMocks
    private SerenityEventAdapter serenityEventAdapter;

    @Test
    void onChatInputInteractionRoutesGetInventoryCommand() {
        ChatInputInteractionEvent event = mock(ChatInputInteractionEvent.class);
        when(event.getCommandName()).thenReturn("get-inventory");

        InteractionCallbackSpecDeferReplyMono deferReplyMono = mock(InteractionCallbackSpecDeferReplyMono.class);
        when(event.deferReply()).thenReturn(deferReplyMono);
        when(deferReplyMono.then(any(Mono.class))).thenAnswer(invocation -> invocation.getArgument(0));

        Message message = mock(Message.class);
        when(inventoryService.getCharacterInventory(event)).thenReturn(Mono.just(message));

        Publisher<?> response = serenityEventAdapter.onChatInputInteraction(event);

        StepVerifier.create(Mono.from(response))
                .expectNextMatches(msg -> msg == message)
                .verifyComplete();

        verify(event).deferReply();
        verify(inventoryService).getCharacterInventory(event);
    }
}
