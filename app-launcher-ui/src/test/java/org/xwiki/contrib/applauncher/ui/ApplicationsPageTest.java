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
package org.xwiki.contrib.applauncher.ui;

import java.net.URI;
import java.util.List;
import java.util.Optional;

import org.jsoup.nodes.Document;
import org.jsoup.nodes.Element;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.xwiki.contrib.applauncher.Category;
import org.xwiki.contrib.applauncher.Label;
import org.xwiki.contrib.applauncher.Shortcut;
import org.xwiki.contrib.applauncher.script.AppLauncherScriptService;
import org.xwiki.model.reference.DocumentReference;
import org.xwiki.rendering.internal.macro.message.InfoMessageMacro;
import org.xwiki.script.service.ScriptService;
import org.xwiki.test.annotation.ComponentList;
import org.xwiki.test.page.HTML50ComponentList;
import org.xwiki.test.page.PageTest;
import org.xwiki.test.page.XWikiSyntax21ComponentList;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.Mockito.when;

/**
 * Page tests for {@code AppLauncher.WebHome}: the page groups the shortcuts of the catalog by category, with every value
 * escaped, and only offers the favorites to a connected user.
 *
 * @version $Id$
 */
@HTML50ComponentList
@XWikiSyntax21ComponentList
@ComponentList({ InfoMessageMacro.class })
class ApplicationsPageTest extends PageTest
{
    private static final DocumentReference PAGE = new DocumentReference("xwiki", "AppLauncher", "WebHome");

    private static final Category DEV = new Category("dev", "Development", 1, false);

    private static final Category OFFICE = new Category("office", "Back <b>Office</b>", 2, false);

    private static final Category EMPTY = new Category("empty", "Empty", 3, false);

    private AppLauncherScriptService appLauncherService;

    @BeforeEach
    void setUp() throws Exception
    {
        this.appLauncherService = this.componentManager.registerMockComponent(ScriptService.class, "appLauncher",
            AppLauncherScriptService.class, false);
        when(this.appLauncherService.getCategories(false)).thenReturn(List.of(DEV, OFFICE, EMPTY));
        when(this.appLauncherService.getShortcuts(false)).thenReturn(List.of(
            new Shortcut("wiki", "Wiki", "Internal \"wiki\" & more", "dev", URI.create("https://wiki.example.org/?a=1&b=2"),
                Optional.empty(), false, false),
            new Shortcut("ci", "CI <script>alert(1)</script>", "", "dev", URI.create("https://ci.example.org"),
                Optional.of("/logo/ci.png"), true, false),
            new Shortcut("mail", "Mail", "Mail box", "office", URI.create("https://mail.example.org"),
                Optional.empty(), false, false, true, "beta"),
            new Shortcut("chat", "Chat", "", "office", URI.create("https://chat.example.org"),
                Optional.empty(), false, false, false, "old"),
            new Shortcut("board", "Board", "", "office", URI.create("https://board.example.org"),
                Optional.empty(), false, false, false, "<b>xss</b>")));
        when(this.appLauncherService.getLabel("beta")).thenReturn(new Label("beta", "Beta <i>", false));
        when(this.appLauncherService.getLabel("old")).thenReturn(new Label("old", "Old", true));
        this.context.setUserReference(null);

        loadPage(PAGE);
    }

    @Test
    void groupsTheShortcutsByCategory() throws Exception
    {
        Document document = renderHTMLPage(PAGE);

        // The category without shortcut is not displayed.
        assertEquals(List.of("dev", "office"), document.select("section.app-launcher-page-category")
            .eachAttr("data-app-launcher-category"));
        assertNotNull(document.getElementById("app-launcher-page-search"));
    }

    @Test
    void cardsHaveTheMarkupOfTheBarDisplay() throws Exception
    {
        Document document = renderHTMLPage(PAGE);

        Element block = document.selectFirst("section[data-app-launcher-category=dev] .app-launcher-block");
        assertTrue(block.hasClass("app-launcher-bar"));
        assertEquals("true", block.attr("data-app-launcher-actions"));
        assertNotNull(block.attr("data-app-launcher-labels"));
        Element link = block.selectFirst("li[data-app-launcher-id=wiki] a.app-launcher-card-link");
        assertEquals("https://wiki.example.org/?a=1&b=2", link.attr("href"));
        assertEquals("Internal \"wiki\" & more", link.attr("title"));
        assertEquals("_blank", link.attr("target"));
        assertEquals("noopener noreferrer", link.attr("rel"));
        // Without logo: the initial of the name.
        assertEquals("W", link.selectFirst("span.app-launcher-initial").text());
        assertEquals("/logo/ci.png", block.selectFirst("li[data-app-launcher-id=ci] img.app-launcher-card-icon")
            .attr("src"));
    }

    @Test
    void escapesTheValues() throws Exception
    {
        Document document = renderHTMLPage(PAGE);

        assertNull(document.selectFirst("script:containsData(alert)"));
        assertEquals("CI <script>alert(1)</script>",
            document.selectFirst("li[data-app-launcher-id=ci] .app-launcher-card-name").text());
        assertEquals("Back <b>Office</b>", document.selectFirst("section[data-app-launcher-category=office] h2").text());
    }

    @Test
    void displaysTheLabelOfAShortcut() throws Exception
    {
        Document document = renderHTMLPage(PAGE);

        // The text is escaped, and the label sits next to the "Recommended" badge, which it doesn't replace.
        Element mail = document.selectFirst("li[data-app-launcher-id=mail]");
        assertEquals("Beta <i>", mail.selectFirst(".app-launcher-badge-label").text());
        assertEquals(2, mail.select(".app-launcher-badge").size());
        assertNull(mail.selectFirst(".app-launcher-badge-label i"));
        // No label, archived label (the catalog refuses to archive a label that is in use, but a shortcut may
        // keep one when it is archived itself) and unknown label: nothing is displayed.
        assertNull(document.selectFirst("li[data-app-launcher-id=ci] .app-launcher-badge"));
        assertNull(document.selectFirst("li[data-app-launcher-id=chat] .app-launcher-badge-label"));
        assertNull(document.selectFirst("li[data-app-launcher-id=board] .app-launcher-badge-label"));
    }

    @Test
    void guestHasNoFavorites() throws Exception
    {
        Document document = renderHTMLPage(PAGE);

        assertNull(document.selectFirst("[data-app-launcher-user]"));
        assertNull(document.selectFirst(".app-launcher-page-mine, .app-launcher-page-recommended"));
        // A guest has no tabs, only the buttons of the categories which have applications.
        assertNull(document.selectFirst(".app-launcher-page-tab"));
        assertEquals(List.of("all", "category:dev", "category:office"),
            document.select("button.app-launcher-page-filter").eachAttr("data-filter"));
        assertEquals("Back <b>Office</b>", document.selectFirst("button[data-filter=category:office]").text());
        assertNull(document.selectFirst("nav b"));
    }

    @Test
    void connectedUserHasFavorites() throws Exception
    {
        this.context.setUserReference(new DocumentReference("xwiki", "XWiki", "alice"));

        Document document = renderHTMLPage(PAGE);

        assertEquals(List.of("all", "mine"), document.select(".app-launcher-page-tab").eachAttr("data-filter"));
        assertEquals("true", document.selectFirst(".app-launcher-page-tab[data-filter=all]").attr("aria-current"));
        assertTrue(document.selectFirst("section.app-launcher-page-recommended").hasAttr("hidden"));
        // Only the recommended card is marked.
        assertEquals(List.of("mail"), document.select("li[data-app-launcher-recommended]")
            .eachAttr("data-app-launcher-id"));
        // One block per category, plus "My applications" and the recommended applications.
        assertEquals(4, document.select(".app-launcher-block[data-app-launcher-user=true]").size());
        Element mine = document.selectFirst("section.app-launcher-page-mine");
        assertTrue(mine.hasAttr("hidden"));
        assertTrue(mine.select("li.app-launcher-card").isEmpty());
        assertEquals("applauncher.apps.mine.moveBefore [{0}]", mine.attr("data-move-before"));
    }

    @Test
    void emptyCatalog() throws Exception
    {
        when(this.appLauncherService.getShortcuts(false)).thenReturn(List.of());

        Document document = renderHTMLPage(PAGE);

        assertTrue(document.text().contains("applauncher.apps.catalogEmpty"));
        assertNull(document.getElementById("app-launcher-page"));
    }

    @Test
    void displaysTheNewBadgeInsteadOfTheLabel() throws Exception
    {
        when(this.appLauncherService.isNew(argThat(shortcut -> shortcut != null && "mail".equals(shortcut.id()))))
            .thenReturn(true);

        Document document = renderHTMLPage(PAGE);

        // The "New" badge takes the place of the label on the tile, the "Recommended" badge stays.
        Element mail = document.selectFirst("li[data-app-launcher-id=mail]");
        assertEquals("applauncher.actions.new", mail.selectFirst(".app-launcher-badge-new").text());
        assertNull(mail.selectFirst(".app-launcher-badge-label"));
        assertEquals(2, mail.select(".app-launcher-badge").size());
        // The other shortcuts are not new.
        assertNull(document.selectFirst("li[data-app-launcher-id=ci] .app-launcher-badge-new"));
        assertNotNull(document.selectFirst("li[data-app-launcher-id=wiki]"));
    }
}
