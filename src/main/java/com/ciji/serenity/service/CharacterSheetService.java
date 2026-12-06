package com.ciji.serenity.service;

import com.ciji.serenity.enums.Modifier;
import com.ciji.serenity.model.CharacterSheet;
import com.ciji.serenity.model.SheetRow;
import com.ciji.serenity.model.SheetMatrix;
import com.ciji.serenity.repository.CharacterSheetRepository;
import com.google.api.services.sheets.v4.model.BatchGetValuesResponse;
import com.google.api.services.sheets.v4.model.ValueRange;
import discord4j.core.event.domain.interaction.ChatInputInteractionEvent;
import discord4j.core.object.component.ActionRow;
import discord4j.core.object.component.Button;
import discord4j.core.object.entity.Message;
import discord4j.core.spec.InteractionFollowupCreateMono;
import discord4j.core.spec.InteractionFollowupCreateSpec;
import lombok.RequiredArgsConstructor;
import lombok.SneakyThrows;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.text.WordUtils;
import org.springframework.stereotype.Service;
import reactor.core.publisher.Mono;
import reactor.core.scheduler.Schedulers;

import java.io.IOException;
import java.security.GeneralSecurityException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Slf4j
public class CharacterSheetService {

    private static final List<String> MFD_HEADERS = Arrays.stream(Modifier.values()).map(Modifier::getModifier).toList();

    private final CharacterSheetRepository characterSheetRepository;
    private final CharacterSheetDetailsService characterSheetDetailsService;

    public Mono<Message> getCharacter(ChatInputInteractionEvent event) {
        String characterName = SheetsUtil.getParameterValue(event, "name");

        return getCharacterSheet(characterName, event.getInteraction().getUser().getId().asString())
                .flatMap(characterSheet -> {
                    Button button = Button.link("https://docs.google.com/spreadsheets/d/" + characterSheet.getId(), "Sheet");
                    return event.createFollowup(InteractionFollowupCreateSpec.builder()
                            .content("Character **" + characterName + "**:")
                            .components(List.of(ActionRow.of(button)))
                            .build());
                })
                .switchIfEmpty(createMissingCharacterFollowup(event, characterName));
    }

    public Mono<Message> getAllCharacters(ChatInputInteractionEvent event) {
        return Mono.fromCallable(() -> characterSheetRepository.findAllByOwnerId(event.getInteraction().getUser().getId().asString()))
                .subscribeOn(Schedulers.boundedElastic())
                .map(characterList -> characterList.stream().map(CharacterSheet::getName).collect(Collectors.joining(",")))
                .flatMap(characters -> event.createFollowup("Here's the list of all characters you own:\n**" + characters + "**"));
    }

    public Mono<Message> addCharacter(ChatInputInteractionEvent event) {
        String characterSheetUrl = SheetsUtil.getParameterValue(event, "url");
        String characterName = SheetsUtil.getParameterValue(event, "name");
        CharacterSheet characterSheet = new CharacterSheet();
        characterSheet.setId(characterSheetUrl.split("/")[5]);
        characterSheet.setName(WordUtils.capitalize(characterName.toLowerCase(Locale.ROOT)));
        characterSheet.setOwnerId(event.getInteraction().getUser().getId().asString());

        log.info("Adding character {} to database", characterName);
        return Mono.fromCallable(() -> characterSheetRepository.save(characterSheet))
                .subscribeOn(Schedulers.boundedElastic())
                .flatMap(_ -> event.createFollowup("Character sheet added.\n**Note:** " +
                        "It takes some time for the character data to become available for use. Use **/refresh-character-data** to force an immediate refresh of the database." +
                        "This process will take a few minutes."));
    }

    public Mono<Message> updateCharacter(ChatInputInteractionEvent event) {
        String characterName = SheetsUtil.getParameterValue(event, "name");
        String ownerId = SheetsUtil.getParameterValue(event, "owner-id");

        return Mono.fromCallable(() -> characterSheetRepository.findByName(WordUtils.capitalize(characterName.toLowerCase(Locale.ROOT))))
                .subscribeOn(Schedulers.boundedElastic())
                .flatMap(Mono::justOrEmpty)
                .flatMap(characterSheet -> {
                    characterSheet.setOwnerId(ownerId);
                    return Mono.fromCallable(() -> characterSheetRepository.save(characterSheet))
                            .subscribeOn(Schedulers.boundedElastic())
                            .flatMap(_ -> event.createFollowup(InteractionFollowupCreateSpec.builder()
                                    .content("Character **" + characterName + "** has been updated with ownerId " + ownerId + ".")
                                    .build()));
                })
                .switchIfEmpty(createMissingCharacterFollowup(event, characterName));
    }

    public Mono<Message> removeCharacter(ChatInputInteractionEvent event) {
        String characterName = SheetsUtil.getParameterValue(event, "name");

        return getCharacterSheet(characterName, event.getInteraction().getUser().getId().asString())
                .flatMap(characterSheet -> {
                    log.info("Removing character {} from database", characterName);
                    return Mono.fromRunnable(() -> characterSheetRepository.delete(characterSheet))
                            .subscribeOn(Schedulers.boundedElastic())
                            .then(event.createFollowup("Character sheet deleted"));
                })
                .switchIfEmpty(createMissingCharacterFollowup(event, characterName));
    }

    @SneakyThrows
    public Mono<Message> readSheetValue(ChatInputInteractionEvent event) {
        String characterName = SheetsUtil.getParameterValue(event, "name");

        return getCharacterSheet(characterName, event.getInteraction().getUser().getId().asString())
                .flatMap(characterSheet -> {
                    String sheetValue = SheetsUtil.getParameterValue(event, "value");
                    List<String> ranges = List.of("'Shadow Spells'!C2:C115", "'Shadow Spells'!I2:I115");

                    BatchGetValuesResponse readResult;
                    try {
                        readResult = characterSheetDetailsService.getSpreadsheetMatrix(characterSheet, ranges);
                    } catch (IOException | GeneralSecurityException e) {
                        log.error("Cannot access character sheet");
                        return event.createFollowup("Cannot access character sheet. Please add the bot (serenity-bot@serenitybot.iam.gserviceaccount.com) as an editor to the character sheet and/or make the sheet viewable to everyone with the link.");
                    }
                    sheetValue = WordUtils.capitalize(sheetValue.toLowerCase(Locale.ROOT));
                    ValueRange spells = readResult.getValueRanges().getFirst();
                    ValueRange descriptions = readResult.getValueRanges().get(1);
                    int requestedSpell = spells.getValues().indexOf(List.of(sheetValue));

                    return event.createFollowup(InteractionFollowupCreateSpec.builder()
                            .content(sheetValue + "'s **Description** is: " + descriptions.getValues().get(requestedSpell))
                            .build());
                })
                .switchIfEmpty(createMissingCharacterFollowup(event, characterName));
    }

    public Mono<CharacterSheet> getCharacterSheet(String characterName, String ownerId) {
        log.info("Retrieving character {} for user {}", characterName, ownerId);
        return Mono.fromCallable(() -> characterSheetRepository.findByNameAndOwnerId(WordUtils.capitalize(characterName.toLowerCase(Locale.ROOT)), ownerId))
                .subscribeOn(Schedulers.boundedElastic());
    }

    public Mono<Message> getCharacterSkills(ChatInputInteractionEvent event) {
        String characterName = SheetsUtil.getParameterValue(event, "character-name");

        return getCharacterSheet(characterName, event.getInteraction().getUser().getId().asString())
                .flatMap(characterSheet -> {
                    SheetMatrix skillMatrix = characterSheetDetailsService.getCharacterSheetDetails(characterSheet).getSkillMatrix();
                    if (skillMatrix == null) {
                        return event.createFollowup("No skills found for " + characterName);
                    }
                    return event.createFollowup(InteractionFollowupCreateSpec.builder()
                            .content(characterName + "'s **Skills** are: " + SheetsUtil.toMatrixTable(MFD_HEADERS, withSkillRowLabels(skillMatrix)))
                            .build());
                })
                .switchIfEmpty(Mono.defer(() -> createMissingCharacterFollowup(event, characterName)));
    }

    private static List<SheetRow> withSkillRowLabels(SheetMatrix skillMatrix) {
        List<String> names = skillMatrix.getHeaders();
        List<SheetRow> rows = new ArrayList<>();
        for (int i = 0; i < skillMatrix.getRows().size(); i++) {
            List<String> row = new ArrayList<>();
            row.add(i < names.size() ? names.get(i) : "");
            row.addAll(skillMatrix.getRows().get(i).getRow());
            SheetRow labelled = new SheetRow();
            labelled.setRow(row);
            rows.add(labelled);
        }
        return rows;
    }

    private static InteractionFollowupCreateMono createMissingCharacterFollowup(ChatInputInteractionEvent event, String characterName) {
        log.error("Character {} not found for user {}", characterName, event.getInteraction().getUser().getId().asString());
        return event.createFollowup("Character not found");
    }
}
