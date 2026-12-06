package com.ciji.serenity.service;

import com.ciji.serenity.config.GoogleAuthorizeUtil;
import com.ciji.serenity.model.SheetRow;
import com.google.api.client.googleapis.apache.v2.GoogleApacheHttpTransport;
import com.google.api.client.json.gson.GsonFactory;
import com.google.api.services.sheets.v4.Sheets;
import com.google.auth.http.HttpCredentialsAdapter;
import com.google.auth.oauth2.GoogleCredentials;
import discord4j.core.event.domain.interaction.ChatInputInteractionEvent;
import discord4j.core.object.command.ApplicationCommandInteractionOption;
import discord4j.core.object.command.ApplicationCommandInteractionOptionValue;

import java.io.IOException;
import java.security.GeneralSecurityException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

public class SheetsUtil {
    private static final String APPLICATION_NAME = "Serenity Bot";

    public static Sheets getSheetsService() throws IOException, GeneralSecurityException {
        GoogleCredentials credentials = GoogleAuthorizeUtil.authorize();
        return new Sheets.Builder(
                GoogleApacheHttpTransport.newTrustedTransport(),
                GsonFactory.getDefaultInstance(), new HttpCredentialsAdapter(credentials))
                .setApplicationName(APPLICATION_NAME)
                .build();
    }

    public static String getParameterValue(ChatInputInteractionEvent event, String name) {
        return event
                .getOption(name)
                .flatMap(ApplicationCommandInteractionOption::getValue)
                .map(ApplicationCommandInteractionOptionValue::asString)
                .orElse("");
    }

    public static String toMatrixTable(List<String> colHeaders, List<SheetRow> rows) {
        int cols = colHeaders.size() + 1;

        List<List<String>> cells = new ArrayList<>();
        List<String> header = new ArrayList<>();
        header.add("");
        header.addAll(colHeaders);
        cells.add(header);
        cells.addAll(rows.stream().map(r -> dropBlankValues(r.getRow())).toList());

        int[] widths = new int[cols];
        Arrays.fill(widths, 1);
        for (List<String> row : cells)
            for (int c = 0; c < cols; c++)
                widths[c] = Math.max(widths[c], cell(row, c).length());

        StringBuilder sb = new StringBuilder("```\n");
        for (int r = 0; r < cells.size(); r++) {
            List<String> row = cells.get(r);
            for (int c = 0; c < cols; c++) {
                String fmt = (c == 0) ? "%-" + widths[c] + "s" : "%" + widths[c] + "s";
                sb.append(String.format(fmt, cell(row, c)));
                if (c == 0) sb.append(" │ ");
                else if (c < cols - 1) sb.append("  ");
            }
            sb.append('\n');
            if (r == 0) {
                int total = widths[0] + 3;
                for (int c = 1; c < cols; c++) total += widths[c] + (c < cols - 1 ? 2 : 0);
                sb.repeat("─", widths[0] + 1).append("┼")
                  .repeat("─", total - widths[0] - 2).append('\n');
            }
        }
        return sb.append("```").toString();
    }

    private static List<String> dropBlankValues(List<String> row) {
        List<String> result = new ArrayList<>();
        for (int i = 0; i < row.size(); i++) {
            if (i == 0 || !row.get(i).isBlank()) result.add(row.get(i));
        }
        return result;
    }

    private static String cell(List<String> row, int c) {
        return c < row.size() ? row.get(c) : "";
    }
}
