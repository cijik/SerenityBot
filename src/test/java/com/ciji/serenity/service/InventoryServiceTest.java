package com.ciji.serenity.service;

import com.ciji.serenity.model.CharacterSheet;
import com.ciji.serenity.model.CharacterSheetDetails;
import com.ciji.serenity.model.SheetMatrix;
import com.ciji.serenity.model.SheetRow;
import discord4j.common.util.Snowflake;
import discord4j.core.event.domain.interaction.ChatInputInteractionEvent;
import discord4j.core.object.command.ApplicationCommandInteractionOption;
import discord4j.core.object.command.ApplicationCommandInteractionOptionValue;
import discord4j.core.object.command.Interaction;
import discord4j.core.object.entity.Message;
import discord4j.core.object.entity.User;
import discord4j.core.spec.InteractionFollowupCreateMono;
import discord4j.core.spec.InteractionFollowupCreateSpec;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import reactor.core.publisher.Mono;
import reactor.test.StepVerifier;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class InventoryServiceTest {

    @Mock
    private CharacterSheetService characterSheetService;

    @Mock
    private CharacterSheetDetailsService characterSheetDetailsService;

    @Mock
    private ChatInputInteractionEvent event;

    @InjectMocks
    private InventoryService inventoryService;

    private CharacterSheet characterSheet;
    private CharacterSheetDetails characterSheetDetails;

    @BeforeEach
    void setUp() {
        Interaction interaction = mock(Interaction.class);
        User user = mock(User.class);
        Snowflake snowflake = mock(Snowflake.class);

        when(event.getInteraction()).thenReturn(interaction);
        when(interaction.getUser()).thenReturn(user);
        when(user.getId()).thenReturn(snowflake);
        when(snowflake.asString()).thenReturn("12345");

        ApplicationCommandInteractionOption option = mock(ApplicationCommandInteractionOption.class);
        ApplicationCommandInteractionOptionValue optionValue = mock(ApplicationCommandInteractionOptionValue.class);
        when(event.getOption("character-name")).thenReturn(Optional.of(option));
        when(option.getValue()).thenReturn(Optional.of(optionValue));
        when(optionValue.asString()).thenReturn("VaultDweller");

        characterSheet = new CharacterSheet();
        characterSheet.setName("VaultDweller");
        characterSheet.setOwnerId("12345");

        characterSheetDetails = new CharacterSheetDetails();
        characterSheetDetails.setName("VaultDweller");

        when(characterSheetService.getCharacterSheet("VaultDweller", "12345"))
                .thenReturn(Mono.just(characterSheet));
        when(characterSheetDetailsService.getCharacterSheetDetails(characterSheet))
                .thenReturn(characterSheetDetails);

        when(event.createFollowup(any(InteractionFollowupCreateSpec.class))).thenAnswer(invocation -> {
            InteractionFollowupCreateSpec spec = invocation.getArgument(0);
            Message message = mock(Message.class);
            lenient().when(message.getContent()).thenReturn(spec.content().get());
            return Mono.just(message);
        });
        when(event.createFollowup(anyString())).thenAnswer(invocation -> {
            String content = invocation.getArgument(0);
            return InteractionFollowupCreateMono.of(event).withContent(content);
        });
    }

    @Test
    void getCharacterInventoryReturnsEmptyWhenInventoryMatrixIsNull() {
        characterSheetDetails.setInventoryMatrix(null);

        Mono<Message> result = inventoryService.getCharacterInventory(event);

        StepVerifier.create(result)
                .expectNextMatches(msg -> msg.getContent().equals("**VaultDweller's Inventory:**\n*Empty*"))
                .verifyComplete();

        verify(event).createFollowup("**VaultDweller's Inventory:**\n*Empty*");
    }

    @Test
    void getCharacterInventoryReturnsEmptyWhenInventoryMatrixRowsAreEmpty() {
        SheetMatrix matrix = new SheetMatrix();
        matrix.setRows(Collections.emptyList());
        characterSheetDetails.setInventoryMatrix(matrix);

        Mono<Message> result = inventoryService.getCharacterInventory(event);

        StepVerifier.create(result)
                .expectNextMatches(msg -> msg.getContent().equals("**VaultDweller's Inventory:**\n*Empty*"))
                .verifyComplete();

        verify(event).createFollowup("**VaultDweller's Inventory:**\n*Empty*");
    }

    @Test
    void getCharacterInventoryFormatsItemsWithAllAttributes() {
        SheetMatrix matrix = new SheetMatrix();
        SheetRow row1 = new SheetRow();
        row1.setRow(List.of("10mm Pistol", "3", "1", "150", "3", "150"));
        SheetRow row2 = new SheetRow();
        row2.setRow(List.of("Stimpak", "0.5", "5", "25", "2.5", "125"));
        matrix.setRows(List.of(row1, row2));
        characterSheetDetails.setInventoryMatrix(matrix);

        Mono<Message> result = inventoryService.getCharacterInventory(event);

        String expected = "**VaultDweller's Inventory:**\n" +
                "**10mm Pistol** (Weight: 3, Amount: 1, Value: 150, Total weight: 3, Total value: 150)\n" +
                "**Stimpak** (Weight: 0.5, Amount: 5, Value: 25, Total weight: 2.5, Total value: 125)\n";

        StepVerifier.create(result)
                .expectNextMatches(msg -> msg.getContent().equals(expected))
                .verifyComplete();
    }

    @Test
    void getCharacterInventoryFormatsPartialAttributesAndItemWithoutDetails() {
        SheetMatrix matrix = new SheetMatrix();
        SheetRow row1 = new SheetRow();
        row1.setRow(List.of("Combat Knife", "1", "", "50"));
        SheetRow row2 = new SheetRow();
        row2.setRow(List.of("Bobby Pin", "", "10", "", "", ""));
        SheetRow row3 = new SheetRow();
        row3.setRow(List.of("Vault 13 Canteen"));
        matrix.setRows(List.of(row1, row2, row3));
        characterSheetDetails.setInventoryMatrix(matrix);

        Mono<Message> result = inventoryService.getCharacterInventory(event);

        String expected = "**VaultDweller's Inventory:**\n" +
                "**Combat Knife** (Weight: 1, Value: 50)\n" +
                "**Bobby Pin** (Amount: 10)\n" +
                "**Vault 13 Canteen**\n";

        StepVerifier.create(result)
                .expectNextMatches(msg -> msg.getContent().equals(expected))
                .verifyComplete();
    }

    @Test
    void getCharacterInventorySkipsEmptyOrBlankRows() {
        SheetMatrix matrix = new SheetMatrix();
        SheetRow row1 = new SheetRow();
        row1.setRow(List.of(""));
        SheetRow row2 = new SheetRow();
        row2.setRow(List.of("   ", "1", "2"));
        SheetRow row3 = new SheetRow();
        row3.setRow(Collections.emptyList());
        SheetRow row4 = new SheetRow();
        row4.setRow(List.of("RadAway", "0.25", "2"));
        matrix.setRows(List.of(row1, row2, row3, row4));
        characterSheetDetails.setInventoryMatrix(matrix);

        Mono<Message> result = inventoryService.getCharacterInventory(event);

        String expected = "**VaultDweller's Inventory:**\n" +
                "**RadAway** (Weight: 0.25, Amount: 2)\n";

        StepVerifier.create(result)
                .expectNextMatches(msg -> msg.getContent().equals(expected))
                .verifyComplete();
    }

    @Test
    void getCharacterInventoryEscapesMarkdownInNames() {
        characterSheetDetails.setName("Vault*Dweller_1~`|>\\");
        SheetMatrix matrix = new SheetMatrix();
        SheetRow row = new SheetRow();
        row.setRow(List.of("Item*With_Special~Chars`>|\\", "1"));
        matrix.setRows(List.of(row));
        characterSheetDetails.setInventoryMatrix(matrix);

        Mono<Message> result = inventoryService.getCharacterInventory(event);

        String expected = "**Vault\\*Dweller\\_1\\~\\`\\|\\>\\\\'s Inventory:**\n" +
                "**Item\\*With\\_Special\\~Chars\\`\\>\\|\\\\** (Weight: 1)\n";

        StepVerifier.create(result)
                .expectNextMatches(msg -> msg.getContent().equals(expected))
                .verifyComplete();
    }

    @Test
    void getCharacterInventorySplitsMessagesWhenExceedingDiscordLimit() {
        SheetMatrix matrix = new SheetMatrix();
        List<SheetRow> rows = new ArrayList<>();
        // Generate enough items to exceed 2000 chars limit across messages
        for (int i = 0; i < 40; i++) {
            SheetRow row = new SheetRow();
            row.setRow(List.of("Long Item Name Number " + i + " with detailed description placeholder",
                    "10.5", "100", "5000", "1050.0", "500000"));
            rows.add(row);
        }
        matrix.setRows(rows);
        characterSheetDetails.setInventoryMatrix(matrix);

        Mono<Message> result = inventoryService.getCharacterInventory(event);

        StepVerifier.create(result)
                .expectNextCount(1)
                .verifyComplete();

        ArgumentCaptor<String> captor = ArgumentCaptor.forClass(String.class);
        verify(event, atLeast(2)).createFollowup(captor.capture());

        List<String> messages = captor.getAllValues();
        for (String msg : messages) {
            assertThat(msg.length()).isLessThanOrEqualTo(2000);
        }
        assertThat(messages.getFirst()).startsWith("**VaultDweller's Inventory:**\n");
    }
}
