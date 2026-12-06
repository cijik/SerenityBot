package com.ciji.serenity.service;

import com.ciji.serenity.model.SheetRow;
import discord4j.core.event.domain.interaction.ChatInputInteractionEvent;
import discord4j.core.object.command.ApplicationCommandInteractionOption;
import discord4j.core.object.command.ApplicationCommandInteractionOptionValue;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class SheetsUtilTest {

    @Test
    void getParameterValue_returnsEmptyString_whenOptionMissing() {
        ChatInputInteractionEvent event = mock(ChatInputInteractionEvent.class);
        when(event.getOption("name")).thenReturn(Optional.empty());

        assertThat(SheetsUtil.getParameterValue(event, "name")).isEqualTo("");
    }

    @Test
    void getParameterValue_returnsStringValue_whenOptionPresent() {
        ChatInputInteractionEvent event = mock(ChatInputInteractionEvent.class);
        ApplicationCommandInteractionOption option = mock(ApplicationCommandInteractionOption.class);
        ApplicationCommandInteractionOptionValue value = mock(ApplicationCommandInteractionOptionValue.class);

        when(event.getOption("name")).thenReturn(Optional.of(option));
        when(option.getValue()).thenReturn(Optional.of(value));
        when(value.asString()).thenReturn("Character");

        assertThat(SheetsUtil.getParameterValue(event, "name")).isEqualTo("Character");
    }

    private static SheetRow row(String... values) {
        SheetRow sheetRow = new SheetRow();
        sheetRow.setRow(List.of(values));
        return sheetRow;
    }

    @Test
    void toMatrixTable_rendersHeadersLabelsAndValues() {
        String table = SheetsUtil.toMatrixTable(
                List.of("A", "B", "C"),
                List.of(row("X", "1.5", "20", "3"), row("Y", "100", "4.25", "5")));

        assertThat(table).isEqualTo("""
                ```
                  │   A     B  C
                ──┼─────────────
                X │ 1.5    20  3
                Y │ 100  4.25  5
                ```""");
    }

    @Test
    void toMatrixTable_wrapsOutputInCodeBlock() {
        String table = SheetsUtil.toMatrixTable(List.of("A"), List.of(row("X", "1")));

        assertThat(table).startsWith("```\n").endsWith("```");
    }

    @Test
    void toMatrixTable_padsShortRowsWithEmptyCells() {
        String table = SheetsUtil.toMatrixTable(List.of("A", "B"), List.of(row("X", "1")));

        assertThat(table.split("\n")[3]).isEqualTo("X │ 1   ");
    }

    @Test
    void toMatrixTable_ignoresEntriesBeyondHeaderCount() {
        String table = SheetsUtil.toMatrixTable(List.of("A"), List.of(row("X", "1", "999")));

        assertThat(table).doesNotContain("999");
    }

    @Test
    void toMatrixTable_widensColumnsToLongestEntry() {
        String table = SheetsUtil.toMatrixTable(List.of("H"), List.of(row("LongLabel", "12345")));

        String[] lines = table.split("\n");
        assertThat(lines[1]).isEqualTo("          │     H");
        assertThat(lines[3]).isEqualTo("LongLabel │ 12345");
    }

    @Test
    void toMatrixTable_separatorMatchesHeaderLength() {
        String table = SheetsUtil.toMatrixTable(List.of("Alpha", "B"), List.of(row("Row", "1", "22")));

        String[] lines = table.split("\n");
        assertThat(lines[2]).hasSameSizeAs(lines[1]);
    }

    @Test
    void toMatrixTable_dropsBlankValuesBetweenValues() {
        String table = SheetsUtil.toMatrixTable(
                List.of("A", "B"),
                List.of(row("X", "", "1", "", "2")));

        assertThat(table).isEqualTo("""
                ```
                  │ A  B
                ──┼─────
                X │ 1  2
                ```""");
    }

    @Test
    void toMatrixTable_doesNotThrow_whenNoRows() {
        assertThatCode(() -> SheetsUtil.toMatrixTable(List.of("A", "B"), List.of()))
                .doesNotThrowAnyException();
    }
}
