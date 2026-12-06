package com.ciji.serenity.enums;

import com.google.common.collect.ImmutableMap;
import lombok.Getter;

import java.util.Collections;
import java.util.Map;

@Getter
public enum Command {

    ADD_CHARACTER("add-character", "Adds a character sheet to the database",
    "Add a character to the database with a name and link to their Google Sheet. To make the sheet accessible for interactions, please add the bot (serenity-bot@serenitybot.iam.gserviceaccount.com) as an editor to the character sheet and make the sheet viewable to everyone with the link",
    ImmutableMap.of("name", "Name of the character to add",
           "url", "Link to the character's sheet")),

    GET_CHARACTER("get-character", "Retrieves a character's sheet", 
    "Get the link to the character sheet from the database by `name`",
    ImmutableMap.of("name", "Name of the character to retrieve as written when they were added (case insensitive)")),

    GET_ALL_CHARACTERS("get-all-characters", "Retrieves a list of all owned characters",
    "Get a list of all added characters that currently exist in the database",
    Collections.emptyMap()),

    UPDATE_CHARACTER("update-character", "Updates a character sheet in the database",
    "",
    ImmutableMap.of("name", "Name of the character to update",
           "owner-id", "User ID of the character's owner")),

    REMOVE_CHARACTER("remove-character", "Removes the character from the database",
    "Remove the specified previously added character from the database",
    ImmutableMap.of("name", "Name of the character to remove as written when they were added (case insensitive)")),

    READ_SHEET("read-sheet", "Read a shadow spell description",
    "(Subject to change, will fail if response is too large) Get a Shadow Spell's description from a sheet",
    ImmutableMap.of("name", "Name of the character sheet to read from",
           "value", "Name of the Shadow Spell")),

    ROLL_TARGETED("roll-targeted", "Rolls a character's attribute with MFD target",
    "Roll a d100 targeting a specific MFD of a SPECIAL or Skill of a specified character",
    ImmutableMap.of("character-name", "Name of the character sheet to read from as they written when they were added (case insensitive)",
           "rolls-for", "Name of the SPECIAL or Skill to roll from the sheet. Spaces are allowed",
           "with-target-mfd", "Target MFD to check against as one of the following values: 2, 1 1/2, 1, 3/4, 1/2, 1/4, 1/10")),

    ROLL_UNTARGETED("roll-untargeted", "Rolls a character's attribute",
    "Roll a d100 for a specific SPECIAL or Skill of a specified character and get the MFD threshold it passes, with any bonuses or maluses applied",
    ImmutableMap.of("character-name", "Name of the character sheet to read from as they written when they were added (case insensitive)",
           "rolls-for", "Name of the SPECIAL or Skill to roll from the sheet, written plainly. Spaces are allowed",
           "with-step-bonus", "Step bonus or penalty to apply to the roll. Bonus is positive, penalty is negative")),

    ROLL("roll", "Rolls one or several dice",
    "Roll dice as a math expression, e. g. `1d20 + 2d10 + 3`",
    ImmutableMap.of("roll", "The roll expression")),

    SHORT_ROLL("r", ROLL.getShortDesc(), ROLL.getFullDesc(), ROLL.getParamDescs()),

    HELP("help", "Displays full list of commands, or one command in detail",
    "Get a list of all commands and their short descriptions. Specify a `command` to get its full description as well as its parameters",
    ImmutableMap.of("command", "Specific command to get info about")),
    
    DOCS("docs", "Gives a link to the documentation",
    "Returns a link to the full documentation of the bot",
    Collections.emptyMap()),

    SAY("say", "Allows you to post in bot's name",
            "Speak in the bot's name in a specified channel",
            ImmutableMap.of("channel", "ID of the channel to post in",
                            "message", "Message to post")),

    SET_RADIATION("set-radiation", "Set the Rads value of a character",
            "Set the Rads for a specified character",
            ImmutableMap.of("character-name", "Name of the character sheet to read from as they are written when they were added (case insensitive)",
                            "rads", "The amount of rads to set to the character")),

    SET_TEMPERATURE("set-temperature", "Set the Temperature value for a list of characters",
            "Set the Temperature for each character on a specified list",
            ImmutableMap.of("character-names", "List of character sheets to read from as they are written when they were added (case insensitive)",
                            "temperature", "The temperature to set for the character")),

    REFRESH_CHARACTER_DATA("refresh-character-data", "Refresh character data in the database",
            "Trigger a full database refresh of all characters currently stored in the database",
            Collections.emptyMap()),

    RIG("rig", "Rig the upcoming roll",
            "Cause the upcoming roll to fall into a preset range",
            ImmutableMap.of("type", "Type of roll: pass/fail",
                            "is-crit", "Whether the rigged roll should be critical or not: yes/no")),

    UNRIG("unrig", "Unrig the upcoming roll",
            "Cancel the rigging of the next roll",
            Collections.emptyMap()),

    GET_INVENTORY("get-inventory", "Get a character's inventory",
            "Get a character's inventory, both main and extra, listing all items, their weights, amount and value",
            ImmutableMap.of("character-name", "Name of the character to get the inventory for")),

    GET_CHARACTER_SKILLS("get-character-skills", "Get a character's skill table",
            "Get a table of all skills the chosen character has, including their MFDs",
            ImmutableMap.of("character-name", "Name of the character to get the skill table for"));

    private final String command;

    private final String shortDesc;

    private final String fullDesc;

    private final Map<String, String> paramDescs;

    Command(String command, String shortDesc, String fullDesc, Map<String, String> paramDescs) {
        this.command = command;
        this.shortDesc = shortDesc;
        this.fullDesc = fullDesc;
        this.paramDescs = paramDescs;
    }

    public static Command fromString(String value) {
        Command command = null;
        for (Command c : Command.values()) {
            if (c.command.equalsIgnoreCase(value)) {
                command = c;
                break;
            }
        }
        return command;
    }
}
