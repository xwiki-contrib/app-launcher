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
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import javax.inject.Provider;
import javax.ws.rs.WebApplicationException;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.InOrder;
import org.xwiki.contrib.applauncher.Label;
import org.xwiki.contrib.applauncher.Shortcut;
import org.xwiki.contrib.applauncher.ShortcutCatalog;
import org.xwiki.model.reference.WikiReference;
import org.xwiki.security.authorization.ContextualAuthorizationManager;
import org.xwiki.security.authorization.Right;
import org.xwiki.test.junit5.mockito.ComponentTest;
import org.xwiki.test.junit5.mockito.InjectMockComponents;
import org.xwiki.test.junit5.mockito.MockComponent;
import org.xwiki.wiki.descriptor.WikiDescriptorManager;
import org.xwiki.wiki.manager.WikiManagerException;

import com.xpn.xwiki.XWikiContext;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * Unit tests for {@link ShortcutsResource}, including the checks of {@link AbstractAppLauncherResource}.
 *
 * @version $Id$
 */
@ComponentTest
class ShortcutsResourceTest
{
    private static final String WIKI = "subwiki";

    private static final WikiReference WIKI_REFERENCE = new WikiReference(WIKI);

    private static final Shortcut CI = new Shortcut("ci", "CI", "Continuous integration", "dev",
        URI.create("https://ci.example.org"), Optional.of("/xwiki/bin/download/AppLauncher/Media/ci.png"), true, false, true);

    private static final Shortcut LEGACY = new Shortcut("legacy", "Legacy", "", "old",
        URI.create("https://legacy.example.org"), Optional.empty(), false, true);

    @InjectMockComponents
    private ShortcutsResource resource;

    @MockComponent
    private ShortcutCatalog catalog;

    @MockComponent
    private WikiDescriptorManager wikiDescriptorManager;

    @MockComponent
    private ContextualAuthorizationManager authorization;

    @MockComponent
    private Provider<XWikiContext> contextProvider;

    private final XWikiContext xcontext = mock(XWikiContext.class);

    @BeforeEach
    void setUp() throws Exception
    {
        when(this.contextProvider.get()).thenReturn(this.xcontext);
        when(this.xcontext.getWikiId()).thenReturn("xwiki");
        when(this.wikiDescriptorManager.exists(WIKI)).thenReturn(true);
        when(this.authorization.hasAccess(Right.VIEW, WIKI_REFERENCE)).thenReturn(true);
        when(this.catalog.getShortcuts(false)).thenReturn(List.of(CI));
        when(this.catalog.getShortcuts(true)).thenReturn(List.of(CI, LEGACY));
    }

    @Test
    void getShortcutsOfRequestedWiki()
    {
        Map<String, Object> ci = new LinkedHashMap<>();
        ci.put("id", "ci");
        ci.put("reference", "app:ci");
        ci.put("name", "CI");
        ci.put("description", "Continuous integration");
        ci.put("category", "dev");
        ci.put("url", "https://ci.example.org");
        ci.put("iconUrl", "/xwiki/bin/download/AppLauncher/Media/ci.png");
        ci.put("byDefault", true);
        ci.put("recommended", true);
        ci.put("label", null);
        ci.put("isNew", false);
        ci.put("archived", false);

        assertEquals(List.of(ci), this.resource.getShortcuts(WIKI, false));

        InOrder order = inOrder(this.xcontext, this.catalog);
        order.verify(this.xcontext).setWikiId(WIKI);
        order.verify(this.catalog).getShortcuts(false);
        order.verify(this.xcontext).setWikiId("xwiki");
    }

    @Test
    void getShortcutWithLabel()
    {
        Shortcut labeled = new Shortcut("ci", "CI", "", "dev", URI.create("https://ci.example.org"), Optional.empty(),
            false, false, false, "beta");
        Shortcut archivedLabel = new Shortcut("git", "Git", "", "dev", URI.create("https://git.example.org"),
            Optional.empty(), false, false, false, "old");
        Shortcut unknownLabel = new Shortcut("wiki", "Wiki", "", "dev", URI.create("https://wiki.example.org"),
            Optional.empty(), false, false, false, "missing");
        when(this.catalog.getShortcuts(false)).thenReturn(List.of(labeled, archivedLabel, unknownLabel));
        when(this.catalog.getLabel("beta")).thenReturn(Optional.of(new Label("beta", "Beta", false)));
        when(this.catalog.getLabel("old")).thenReturn(Optional.of(new Label("old", "Old", true)));
        when(this.catalog.getLabel("missing")).thenReturn(Optional.empty());

        List<Map<String, Object>> shortcuts = this.resource.getShortcuts(WIKI, false);

        assertEquals("Beta", shortcuts.get(0).get("label"));
        // An archived or unknown label is not displayed.
        assertEquals(null, shortcuts.get(1).get("label"));
        assertEquals(null, shortcuts.get(2).get("label"));
    }

    @Test
    void getNewShortcut()
    {
        when(this.catalog.isNew(CI)).thenReturn(true);

        List<Map<String, Object>> shortcuts = this.resource.getShortcuts(WIKI, false);

        assertEquals(true, shortcuts.get(0).get("isNew"));
    }

    @Test
    void getArchivedShortcutsAsAdministrator()
    {
        when(this.authorization.hasAccess(Right.ADMIN, WIKI_REFERENCE)).thenReturn(true);

        List<Map<String, Object>> shortcuts = this.resource.getShortcuts(WIKI, true);

        assertEquals(List.of("ci", "legacy"), shortcuts.stream().map(shortcut -> shortcut.get("id")).toList());
        assertEquals(null, shortcuts.get(1).get("iconUrl"));
        assertEquals(true, shortcuts.get(1).get("archived"));
    }

    @Test
    void archivedShortcutsAreReservedToAdministrators()
    {
        WebApplicationException exception =
            assertThrows(WebApplicationException.class, () -> this.resource.getShortcuts(WIKI, true));

        assertEquals(403, exception.getResponse().getStatus());
        verify(this.catalog, never()).getShortcuts(true);
        verify(this.xcontext).setWikiId("xwiki");
    }

    @Test
    void viewRightIsRequired()
    {
        when(this.authorization.hasAccess(Right.VIEW, WIKI_REFERENCE)).thenReturn(false);

        WebApplicationException exception =
            assertThrows(WebApplicationException.class, () -> this.resource.getShortcuts(WIKI, false));

        assertEquals(403, exception.getResponse().getStatus());
        verify(this.catalog, never()).getShortcuts(false);
        verify(this.xcontext).setWikiId("xwiki");
    }

    @Test
    void unknownWiki() throws Exception
    {
        when(this.wikiDescriptorManager.exists("unknown")).thenReturn(false);

        WebApplicationException exception =
            assertThrows(WebApplicationException.class, () -> this.resource.getShortcuts("unknown", false));

        assertEquals(404, exception.getResponse().getStatus());
        verify(this.xcontext, never()).setWikiId("unknown");
    }

    @Test
    void wikiCannotBeChecked() throws Exception
    {
        WikiManagerException cause = new WikiManagerException("Store error");
        when(this.wikiDescriptorManager.exists(WIKI)).thenThrow(cause);

        WebApplicationException exception =
            assertThrows(WebApplicationException.class, () -> this.resource.getShortcuts(WIKI, false));

        assertEquals(500, exception.getResponse().getStatus());
        assertSame(cause, exception.getCause());
    }
}
