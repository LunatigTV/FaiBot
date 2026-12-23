package de.lunatig.faibot.interactions.halloffame;

import de.lunatig.faibot.config.BotChannel;
import de.lunatig.faibot.services.ExternalReferenceService;
import de.lunatig.faibot.services.PlacementService;
import de.lunatig.faibot.utils.ChannelProvider;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.sql.SQLException;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class HallOfFameServiceTest {

    private ExternalReferenceService externalReferenceService;
    private PlacementService placementService;
    private ChannelProvider channelProvider;
    private HallOfFameComponents hallOfFameComponents;
    private HallOfFameService hallOfFameService;

    @BeforeEach
    void setUp() {
        externalReferenceService = mock(ExternalReferenceService.class);
        placementService = mock(PlacementService.class);
        channelProvider = mock(ChannelProvider.class);
        hallOfFameComponents = mock(HallOfFameComponents.class);
        hallOfFameService = new HallOfFameService(
                externalReferenceService,
                placementService,
                channelProvider,
                hallOfFameComponents
        );
    }

    @Test
    void formatsAllTimeEntriesWithOneBasedPaddedRanks() {
        when(placementService.getHallOfFameData()).thenReturn(List.of(
                new PlacementService.HallOfFameEntry("1", "Alice", 42),
                new PlacementService.HallOfFameEntry("2", "Bob", 37)
        ));

        assertEquals(List.of("**01\\. **Alice (42)", "**02\\. **Bob (37)"),
                     hallOfFameService.getFormattedTopList());
    }

    @Test
    void formatsYearlyEntriesUsingTheRequestedYear() {
        when(placementService.getHallOfFameDataForYear(2025)).thenReturn(List.of(
                new PlacementService.HallOfFameEntry("1", "Alice", 42)
        ));

        assertEquals(List.of("**01\\. **Alice (42)"),
                     hallOfFameService.getFormattedTopListForYear(2025));
        verify(placementService).getHallOfFameDataForYear(2025);
    }

    @Test
    void returnsFalseAndDoesNotUpdateWhenMessageIsMissing() throws SQLException {
        when(externalReferenceService.getHallOfFameMessageId()).thenReturn(-1L);

        assertFalse(hallOfFameService.updateHallOfFame());

        verify(placementService, never()).getHallOfFameData();
        verify(channelProvider, never()).editComponents(
                any(),
                anyLong(),
                any()
        );
    }

    @Test
    void updatesConfiguredMessageWithAllTimeAndYearlyEntries() throws SQLException {
        when(externalReferenceService.getHallOfFameMessageId()).thenReturn(123L);
        List<String> allTimeEntries = List.of("**01\\. **Alice (42)");
        List<String> yearlyEntries = List.of("**01\\. **Bob (37)");
        when(placementService.getHallOfFameData()).thenReturn(List.of(
                new PlacementService.HallOfFameEntry("1", "Alice", 42)
        ));
        when(placementService.getHallOfFameDataForYear(anyInt())).thenReturn(List.of(
                new PlacementService.HallOfFameEntry("2", "Bob", 37)
        ));
        when(hallOfFameComponents.getHallOfFame(anyList(), anyList(), anyInt())).thenReturn(null);

        assertTrue(hallOfFameService.updateHallOfFame());

        verify(hallOfFameComponents).getHallOfFame(eq(allTimeEntries), eq(yearlyEntries), anyInt());
        verify(channelProvider).editComponents(eq(BotChannel.NIXOS), eq(123L), isNull());
    }

    @Test
    void formatsEmptyDataAsAnEmptyList() {
        when(placementService.getHallOfFameData()).thenReturn(List.of());

        assertEquals(List.of(), hallOfFameService.getFormattedTopList());
    }
}
