package de.lunatig.faibot.interactions.nixos;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

final class NixosTopListParser {

    private static final Pattern ENTRY_PATTERN = Pattern.compile(
            "#(\\d+)\\s+(.+?)\\s*\\(([\\d.]+)\\)|(\\d+)\\.\\s+(.+?)\\s*\\(([\\d.]+)\\s+Lose\\)",
            Pattern.CASE_INSENSITIVE
    );

    private NixosTopListParser() {
    }

    static List<Entry> parse(String rawTopList) {
        List<Entry> entries = new ArrayList<>();
        Matcher matcher = ENTRY_PATTERN.matcher(rawTopList);

        while (matcher.find()) {
            boolean legacyFormat = matcher.group(1) != null;
            int rank = Integer.parseInt(legacyFormat ? matcher.group(1) : matcher.group(4));
            String username = (legacyFormat ? matcher.group(2) : matcher.group(5)).trim();
            long points = Long.parseLong((legacyFormat ? matcher.group(3) : matcher.group(6)).replace(".", ""));
            entries.add(new Entry(rank, username, points));
        }

        return entries;
    }

    record Entry(int rank, String username, long points) {
    }
}
