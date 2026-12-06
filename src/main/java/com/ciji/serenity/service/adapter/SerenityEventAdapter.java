package com.ciji.serenity.service.adapter;

import com.ciji.serenity.config.Client;
import com.ciji.serenity.enums.Command;
import com.ciji.serenity.service.*;
import discord4j.core.event.ReactiveEventAdapter;
import discord4j.core.event.domain.interaction.ChatInputInteractionEvent;
import discord4j.core.object.presence.ClientActivity;
import discord4j.core.object.presence.ClientPresence;
import discord4j.core.object.presence.Status;
import lombok.AllArgsConstructor;
import org.reactivestreams.Publisher;
import org.springframework.core.env.ConfigurableEnvironment;
import org.springframework.stereotype.Component;
import reactor.core.publisher.Mono;
import reactor.core.scheduler.Schedulers;

@Component
@AllArgsConstructor
public class SerenityEventAdapter extends ReactiveEventAdapter {

    private final CharacterSheetService characterSheetService;

    private final RollProcessingService rollProcessingService;

    private final CommandInfoService commandInfoService;

    private final MessageSendingService messageSendingService;

    private final EffectsService effectsService;

    private final CacheRefreshService cacheRefreshService;

    private final InventoryService inventoryService;

    @Override
    public Publisher<?> onChatInputInteraction(ChatInputInteractionEvent event) {
        switch (Command.fromString(event.getCommandName())) {
            case GET_CHARACTER -> {
                return event.deferReply().withEphemeral(true).then(characterSheetService.getCharacter(event));
            }
            case GET_ALL_CHARACTERS -> {
                return event.deferReply().withEphemeral(true).then(characterSheetService.getAllCharacters(event));
            }
            case ADD_CHARACTER -> {
                return event.deferReply().withEphemeral(true).then(characterSheetService.addCharacter(event));
            }
            case UPDATE_CHARACTER -> {
                return event.deferReply().withEphemeral(true).then(characterSheetService.updateCharacter(event));
            }
            case REMOVE_CHARACTER -> {
                return event.deferReply().withEphemeral(true).then(characterSheetService.removeCharacter(event));
            }
            case READ_SHEET -> {
                return event.deferReply().withEphemeral(true).then(characterSheetService.readSheetValue(event));
            }
            case ROLL_TARGETED -> {
                return event.deferReply().then(rollProcessingService.rollTargeted(event));
            }
            case ROLL_UNTARGETED -> {
                return event.deferReply().then(rollProcessingService.rollUntargeted(event));
            }
            case RIG -> {
                return event.deferReply().then(rollProcessingService.rig(event));
            }
            case UNRIG -> {
                return event.deferReply().then(rollProcessingService.unrig(event));
            }
            case ROLL, SHORT_ROLL -> {
                return event.deferReply().then(rollProcessingService.roll(event));
            }
            case HELP -> {
                return event.deferReply().then(commandInfoService.getHelp(event));
            }
            case DOCS -> {
                return event.deferReply().withEphemeral(true).then(commandInfoService.getDocs(event));
            }
            case SAY -> {
                return messageSendingService.sendMessage(event);
            }
            case SET_RADIATION -> {
                return event.deferReply().then(effectsService.setRadiation(event));
            }
            case SET_TEMPERATURE -> {
                return event.deferReply().then(effectsService.setTemperature(event));
            }
            case REFRESH_CHARACTER_DATA -> {
                return event.deferReply().then(Mono.fromCallable(() -> event.createFollowup("Database will be refreshed in a few moments. This may take a while depending on the size of the database.").subscribe())
                        .map(_ -> {
                            cacheRefreshService.refreshSheetData(false);
                            return event.createFollowup("Database has been refreshed successfully.");
                        })
                        .subscribeOn(Schedulers.boundedElastic())
                );
            }
            case GET_INVENTORY -> {
                return event.deferReply().then(inventoryService.getCharacterInventory(event));
            }
            case GET_CHARACTER_SKILLS -> {
                return event.deferReply().withEphemeral(true).then(characterSheetService.getCharacterSkills(event));
            }
        }
        return Mono.empty();
    }

    public void updatePresenceOnCommandInit(ConfigurableEnvironment environment, Client client) {
        String debug = environment.getProperty("debug");
        if (debug != null && !debug.equals("false")) {
            client.getClient().updatePresence(ClientPresence.of(Status.DO_NOT_DISTURB, ClientActivity.custom("Debugging, do not interact"))).subscribe();
        } else {
            client.getClient().updatePresence(ClientPresence.of(Status.ONLINE, ClientActivity.custom("Ready for requests"))).subscribe();
        }
    }
}
