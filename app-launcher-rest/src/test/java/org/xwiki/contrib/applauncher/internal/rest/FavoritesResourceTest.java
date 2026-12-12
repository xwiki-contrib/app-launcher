/*
 * See the NOTICE file distributed with this work for additional
 * information regarding copyright ownership.
 *
 * This is free software; you can redistribute it and/or modify it
 * under the terms of the GNU Lesser General Public License as
 * published by the Free Software Foundation; either version 2.1 of
 * the License, or (at your option) any later version.
 *
 * This software is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE. See the GNU
 * Lesser General Public License for more details.
 *
 * You should have received a copy of the GNU Lesser General Public
 * License along with this software; if not, write to the Free
 * Software Foundation, Inc., 51 Franklin St, Fifth Floor, Boston, MA
 * 02110-1301 USA, or see the FSF site: http://www.fsf.org.
 */
package org.xwiki.contrib.applauncher.internal.rest;

import java.net.URI;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import javax.inject.Provider;
import javax.ws.rs.WebApplicationException;
import javax.ws.rs.core.MediaType;
import javax.ws.rs.core.Response;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.mockito.InOrder;
import org.xwiki.contrib.applauncher.AppLauncherException;
import org.xwiki.contrib.applauncher.AppLauncherException.Reason;
import org.xwiki.contrib.applauncher.Shortcut;
import org.xwiki.contrib.applauncher.ShortcutReference;
import org.xwiki.contrib.applauncher.UserFavoritesManager;
import org.xwiki.csrf.CSRFToken;
import org.xwiki.model.reference.DocumentReference;
import org.xwiki.model.reference.WikiReference;
import org.xwiki.security.authorization.ContextualAuthorizationManager;
import org.xwiki.security.authorization.Right;
import org.xwiki.test.junit5.mockito.ComponentTest;
import org.xwiki.test.junit5.mockito.InjectMockComponents;
import org.xwiki.test.junit5.mockito.MockComponent;
import org.xwiki.wiki.descriptor.WikiDescriptorManager;

import com.xpn.xwiki.XWikiContext;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * Unit tests for {@link FavoritesResource}, including the write checks of {@link AbstractAppLauncherResource}.
 *
 * @version $Id$
 */
@ComponentTest
class FavoritesResourceTest
{
    private static final String WIKI = "subwiki";

    private static final WikiReference WIKI_REFERENCE = new WikiReference(WIKI);

    private static final DocumentReference ALICE = new DocumentReference("xwiki", "XWiki", "Alice");

    private static final String TOKEN = "token";

    private static final Shortcut CI = new Shortcut("ci", "CI", "Continuous integration", "dev",
        URI.create("https://ci.example.org"), Optional.empty(), true, false);

    private static final Shortcut GIT = new Shortcut("git", "Git", "", "dev",
        URI.create("https://git.example.org"), Optional.empty(), false, false);

    @InjectMockComponents
    private FavoritesResource resource;

    @MockComponent
    private UserFavoritesManager favoritesManager;

    @MockComponent
    private WikiDescriptorManager wikiDescriptorManager;

    @MockComponent
    private ContextualAuthorizationManager authorization;

    @MockComponent
    private CSRFToken csrfToken;

    @MockComponent
    private Provider<XWikiContext> contextProvider;

    private final XWikiContext xcontext = mock(XWikiContext.class);

    @BeforeEach
    void setUp() throws Exception
    {
        when(this.contextProvider.get()).thenReturn(this.xcontext);
        when(this.xcontext.getWikiId()).thenReturn("xwiki");
        when(this.xcontext.getUserReference()).thenReturn(ALICE);
        when(this.wikiDescriptorManager.exists(WIKI)).thenReturn(true);
        when(this.authorization.hasAccess(Right.VIEW, WIKI_REFERENCE)).thenReturn(true);
        when(this.csrfToken.isTokenValid(TOKEN)).thenReturn(true);
    }

    @Test
    void getFavoritesOfCurrentUser()
    {
        when(this.favoritesManager.getDisplayedFavorites(ALICE)).thenReturn(List.of(CI, GIT));

        List<Map<String, Object>> favorites = this.resource.getFavorites(WIKI);

        assertEquals(List.of("app:ci", "app:git"), favorites.stream().map(json -> json.get("reference")).toList());
        assertEquals("https://ci.example.org", favorites.get(0).get("url"));
        assertEquals(true, favorites.get(0).get("byDefault"));
        InOrder order = inOrder(this.xcontext, this.favoritesManager);
        order.verify(this.xcontext).setWikiId(WIKI);
        order.verify(this.favoritesManager).getDisplayedFavorites(ALICE);
        order.verify(this.xcontext).setWikiId("xwiki");
    }

    @Test
    void getFavoritesOfGuest()
    {
        when(this.xcontext.getUserReference()).thenReturn(null);
        when(this.favoritesManager.getDisplayedFavorites(null)).thenReturn(List.of(CI));

        assertEquals(List.of("ci"), this.resource.getFavorites(WIKI).stream().map(json -> json.get("id")).toList());
    }

    @Test
    void getFavoritesRequiresViewRight()
    {
        when(this.authorization.hasAccess(Right.VIEW, WIKI_REFERENCE)).thenReturn(false);

        WebApplicationException exception =
            assertThrows(WebApplicationException.class, () -> this.resource.getFavorites(WIKI));

        assertEquals(403, exception.getResponse().getStatus());
        verify(this.favoritesManager, never()).getDisplayedFavorites(any());
    }

    @Test
    void setFavoritesOfCurrentUser() throws Exception
    {
        when(this.favoritesManager.setFavorites(ALICE, List.of(app("git"), app("ci")))).thenReturn(List.of(CI, GIT));

        List<Map<String, Object>> favorites = this.resource.setFavorites(WIKI, TOKEN, body("app:git", "app:ci"));

        assertEquals(List.of("ci", "git"), favorites.stream().map(json -> json.get("id")).toList());
        InOrder order = inOrder(this.xcontext, this.favoritesManager);
        order.verify(this.xcontext).setWikiId(WIKI);
        order.verify(this.favoritesManager).setFavorites(ALICE, List.of(app("git"), app("ci")));
        order.verify(this.xcontext).setWikiId("xwiki");
    }

    @Test
    void setFavoritesWithEmptyList() throws Exception
    {
        when(this.favoritesManager.setFavorites(ALICE, List.of())).thenReturn(List.of(CI));

        assertEquals(1, this.resource.setFavorites(WIKI, TOKEN, body()).size());
    }

    @Test
    void setFavoritesRequiresFormToken() throws Exception
    {
        WebApplicationException exception = assertThrows(WebApplicationException.class,
            () -> this.resource.setFavorites(WIKI, null, body("app:git")));

        assertEquals(403, exception.getResponse().getStatus());
        assertEquals("Invalid or missing form token.", exception.getResponse().getEntity());
        verify(this.csrfToken, never()).isTokenValid(any());
        verify(this.favoritesManager, never()).setFavorites(any(), any());
    }

    @Test
    void setFavoritesRequiresValidFormToken() throws Exception
    {
        WebApplicationException exception = assertThrows(WebApplicationException.class,
            () -> this.resource.setFavorites(WIKI, "forged", body("app:git")));

        assertEquals(403, exception.getResponse().getStatus());
        assertEquals(MediaType.TEXT_PLAIN_TYPE, exception.getResponse().getMediaType());
        verify(this.favoritesManager, never()).setFavorites(any(), any());
    }

    /**
     * Regression test: xwiki.js appends the token to every same-origin request, so a caller that also sets it sends
     * the header twice, merged by the browser into "token, token".
     */
    @Test
    void setFavoritesWithRepeatedFormToken() throws Exception
    {
        when(this.favoritesManager.setFavorites(ALICE, List.of(app("git")))).thenReturn(List.of(GIT));

        assertEquals(1, this.resource.setFavorites(WIKI, TOKEN + ", " + TOKEN, body("app:git")).size());
    }

    @ParameterizedTest
    @CsvSource(delimiter = ';', value = { "token, forged", "forged, token", "token,", "token, ,token", "''" })
    void setFavoritesRejectsRepeatedFormTokenWithInvalidValue(String formToken) throws Exception
    {
        WebApplicationException exception = assertThrows(WebApplicationException.class,
            () -> this.resource.setFavorites(WIKI, formToken, body("app:git")));

        assertEquals(403, exception.getResponse().getStatus());
        verify(this.favoritesManager, never()).setFavorites(any(), any());
    }

    @Test
    void setFavoritesRequiresViewRight() throws Exception
    {
        when(this.authorization.hasAccess(Right.VIEW, WIKI_REFERENCE)).thenReturn(false);

        WebApplicationException exception = assertThrows(WebApplicationException.class,
            () -> this.resource.setFavorites(WIKI, TOKEN, body("app:git")));

        assertEquals(403, exception.getResponse().getStatus());
        verify(this.favoritesManager, never()).setFavorites(any(), any());
    }

    @Test
    void guestCannotSetFavorites() throws Exception
    {
        when(this.xcontext.getUserReference()).thenReturn(null);

        WebApplicationException exception = assertThrows(WebApplicationException.class,
            () -> this.resource.setFavorites(WIKI, TOKEN, body("app:git")));

        assertEquals(401, exception.getResponse().getStatus());
        verify(this.favoritesManager, never()).setFavorites(any(), any());
        verify(this.xcontext).setWikiId("xwiki");
    }

    @Test
    void setFavoritesWithoutBody() throws Exception
    {
        assertBadRequest(null);
    }

    @Test
    void setFavoritesWithoutShortcutList() throws Exception
    {
        assertBadRequest(Map.of("shortcuts", "app:git"));
        assertBadRequest(Map.of("apps", List.of("app:git")));
    }

    @Test
    void setFavoritesWithNonStringReference() throws Exception
    {
        assertBadRequest(Map.of("shortcuts", Arrays.asList("app:git", 3)));
        assertBadRequest(Map.of("shortcuts", Arrays.asList("app:git", null)));
    }

    @Test
    void setFavoritesWithInvalidReference() throws Exception
    {
        Response response = assertBadRequest(body("app:git", "git"));

        assertEquals("The shortcut reference [git] has no source prefix.", response.getEntity());
    }

    @ParameterizedTest
    @CsvSource({ "INVALID, 400", "FORBIDDEN, 403", "NOT_FOUND, 404", "CONFLICT, 409", "ERROR, 500" })
    void appLauncherExceptionIsTranslatedToHTTPStatus(Reason reason, int status) throws Exception
    {
        AppLauncherException cause = new AppLauncherException(reason, "Failure message");
        when(this.favoritesManager.setFavorites(ALICE, List.of(app("git")))).thenThrow(cause);

        WebApplicationException exception = assertThrows(WebApplicationException.class,
            () -> this.resource.setFavorites(WIKI, TOKEN, body("app:git")));

        assertEquals(status, exception.getResponse().getStatus());
        assertEquals("Failure message", exception.getResponse().getEntity());
        assertEquals(MediaType.TEXT_PLAIN_TYPE, exception.getResponse().getMediaType());
        assertSame(cause, exception.getCause());
        verify(this.xcontext).setWikiId("xwiki");
    }

    private Response assertBadRequest(Map<String, Object> body) throws Exception
    {
        WebApplicationException exception = assertThrows(WebApplicationException.class,
            () -> this.resource.setFavorites(WIKI, TOKEN, body));

        assertEquals(400, exception.getResponse().getStatus());
        verify(this.favoritesManager, never()).setFavorites(any(), any());
        return exception.getResponse();
    }

    private static Map<String, Object> body(String... references)
    {
        Map<String, Object> body = new HashMap<>();
        body.put(FavoritesResource.SHORTCUTS, List.of(references));
        return body;
    }

    private static ShortcutReference app(String id)
    {
        return new ShortcutReference("app", id);
    }
}
