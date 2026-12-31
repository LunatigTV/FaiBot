package de.lunatig.faibot.interactions.nixos;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

class NixosTopListParserTest {

    @Test
    void parsesNewMonthlyLoseFormat() {
        String input = "Top 10 Lose (Monat): 1. LunatigTV (251 Lose) | 2. RopierHN (189 Lose) | "
                + "3. MrGal0x (159 Lose)";

        assertEquals(List.of(
                new NixosTopListParser.Entry(1, "LunatigTV", 251),
                new NixosTopListParser.Entry(2, "RopierHN", 189),
                new NixosTopListParser.Entry(3, "MrGal0x", 159)
        ), NixosTopListParser.parse(input));
    }

    @Test
    void continuesToParseLegacyFormat() {
        String input = "#1 lunatigtv (320) - #2 RopierHN (306) - #3 fai_fienix (228) -";

        assertEquals(List.of(
                new NixosTopListParser.Entry(1, "lunatigtv", 320),
                new NixosTopListParser.Entry(2, "RopierHN", 306),
                new NixosTopListParser.Entry(3, "fai_fienix", 228)
        ), NixosTopListParser.parse(input));
    }

    @Test
    void removesThousandsSeparatorsFromCounts() {
        assertEquals(List.of(new NixosTopListParser.Entry(1, "LunatigTV", 1251)),
                     NixosTopListParser.parse("1. LunatigTV (1.251 Lose)"));
    }
}
