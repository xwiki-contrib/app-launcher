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

import java.util.Map;

import javax.inject.Provider;
import javax.ws.rs.WebApplicationException;
import javax.ws.rs.core.Response;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.xwiki.contrib.applauncher.AppLauncherException;
import org.xwiki.contrib.applauncher.AppLauncherException.Reason;
import org.xwiki.contrib.applauncher.ApplicationSuggester;
import org.xwiki.contrib.applauncher.ApplicationSuggestion;
import org.xwiki.csrf.CSRFToken;
import org.xwiki.model.reference.WikiReference;
import org.xwiki.security.authorization.ContextualAuthorizationManager;
import org.xwiki.security.authorization.Right;
import org.xwiki.test.junit5.mockito.ComponentTest;
import org.xwiki.test.junit5.mockito.InjectMockComponents;
import org.xwiki.test.junit5.mockito.MockComponent;
import org.xwiki.wiki.descriptor.WikiDescriptorManager;

import com.xpn.xwiki.XWikiContext;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * Unit tests for {@link SuggestionsResource}.
 *
 * @version $Id$
 */
@ComponentTest
class SuggestionsResourceTest
{
    private static final String WIKI = "xwiki";

    private static final String TOKEN = "token";

    @InjectMockComponents
    private SuggestionsResource resource;

    @MockComponent
    private ApplicationSuggester suggester;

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
        when(this.xcontext.getWikiId()).thenReturn(WIKI);
        when(this.wikiDescriptorManager.exists(WIKI)).thenReturn(true);
        when(this.authorization.hasAccess(Right.VIEW, new WikiReference(WIKI))).thenReturn(true);
        when(this.csrfToken.isTokenValid(TOKEN)).thenReturn(true);
    }

    @Test
    void suggestionIsForwarded() throws Exception
    {
        Response response = this.resource.suggest(WIKI, TOKEN, Map.of("name", "CI", "url", "https://ci.example.org",
            "description", "Builds", "category", "dev", "comment", "Useful", "ignored", 3));

        assertEquals(204, response.getStatus());
        verify(this.suggester).suggest(
            new ApplicationSuggestion("CI", "https://ci.example.org", "Builds", "dev", "Useful"));
    }

    @Test
    void missingOrNonTextPropertiesAreEmpty() throws Exception
    {
        this.resource.suggest(WIKI, TOKEN, Map.of("name", 12));
        this.resource.suggest(WIKI, TOKEN, null);

        verify(this.suggester, org.mockito.Mockito.times(2)).suggest(new ApplicationSuggestion("", "", "", "", ""));
    }

    @Test
    void invalidTokenIsRefused() throws Exception
    {
        WebApplicationException e =
            assertThrows(WebApplicationException.class, () -> this.resource.suggest(WIKI, "other", Map.of()));

        assertEquals(403, e.getResponse().getStatus());
        verify(this.suggester, never()).suggest(org.mockito.ArgumentMatchers.any());
    }

    @Test
    void errorOfTheSuggesterBecomesAnHttpStatus() throws Exception
    {
        doThrow(new AppLauncherException(Reason.INVALID, "Bad name")).when(this.suggester)
            .suggest(org.mockito.ArgumentMatchers.any());

        WebApplicationException e =
            assertThrows(WebApplicationException.class, () -> this.resource.suggest(WIKI, TOKEN, Map.of()));

        assertEquals(400, e.getResponse().getStatus());
        assertEquals("Bad name", e.getResponse().getEntity());
    }
}
