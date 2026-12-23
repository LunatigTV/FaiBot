package de.lunatig.faibot.services;

import com.j256.ormlite.dao.Dao;
import de.lunatig.faibot.data.TwitchUser;
import net.dv8tion.jda.api.interactions.commands.Command;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class TwitchUserServiceTest {

    private Dao<TwitchUser, String> userDao;
    private TwitchUserService twitchUserService;

    @BeforeEach
    @SuppressWarnings("unchecked")
    void setUp() {
        userDao = mock(Dao.class);
        twitchUserService = new TwitchUserService(userDao);
    }

    @Test
    void initializesCaseInsensitiveUsernameLookupsFromDatabase() throws Exception {
        when(userDao.queryForAll()).thenReturn(List.of(
                new TwitchUser("123", "Alice")
        ));

        twitchUserService.initCache();

        assertEquals("123", twitchUserService.getUserIdByName("ALICE"));
        assertEquals("123", twitchUserService.getUserIdByName("alice"));
        assertEquals(List.of(new Command.Choice("Alice", "Alice")), twitchUserService.searchUsers(" ALI "));
    }

    @Test
    void returnsCachedUserWithoutWritingWhenUsernameIsUnchanged() throws Exception {
        TwitchUser user = twitchUserService.recordUser("123", "Alice");

        assertSame(user, twitchUserService.recordUser("123", "Alice"));
        verify(userDao, times(1)).createOrUpdate(user);
    }

    @Test
    void updatesCachedUsernameAndRemovesOldLookupWhenUserIsRenamed() throws Exception {
        twitchUserService.recordUser("123", "OldName");

        TwitchUser renamedUser = twitchUserService.recordUser("123", "NewName");

        assertEquals("NewName", renamedUser.getUsername());
        assertNull(twitchUserService.getUserIdByName("OldName"));
        assertEquals("123", twitchUserService.getUserIdByName("NEWNAME"));
        verify(userDao, times(2)).createOrUpdate(any(TwitchUser.class));
    }

    @Test
    void ignoresNullBlankAndTooShortSearches() throws Exception {
        assertTrue(twitchUserService.searchUsers(null).isEmpty());
        assertTrue(twitchUserService.searchUsers("  ").isEmpty());
        assertTrue(twitchUserService.searchUsers("a").isEmpty());

        verify(userDao, never()).queryForAll();
    }

    @Test
    void limitsSearchResultsToTwentyFiveUsers() throws Exception {
        List<TwitchUser> users = java.util.stream.IntStream.range(0, 30)
                .mapToObj(index -> new TwitchUser(Integer.toString(index), "user" + index))
                .toList();
        when(userDao.queryForAll()).thenReturn(users);

        twitchUserService.initCache();

        assertEquals(25, twitchUserService.searchUsers("user").size());
    }
}
