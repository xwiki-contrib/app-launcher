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
package org.xwiki.contrib.applauncher.internal.livedata;

import java.net.URI;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.xwiki.contrib.applauncher.Category;
import org.xwiki.contrib.applauncher.Label;
import org.xwiki.contrib.applauncher.Shortcut;
import org.xwiki.contrib.applauncher.internal.CatalogSnapshot;
import org.xwiki.contrib.applauncher.internal.CatalogStore;
import org.xwiki.livedata.LiveData;
import org.xwiki.livedata.LiveDataException;
import org.xwiki.livedata.LiveDataPropertyDescriptor;
import org.xwiki.livedata.LiveDataQuery;
import org.xwiki.localization.ContextualLocalizationManager;
import org.xwiki.model.reference.DocumentReference;
import org.xwiki.model.reference.WikiReference;
import org.xwiki.security.authorization.ContextualAuthorizationManager;
import org.xwiki.security.authorization.Right;
import org.xwiki.test.junit5.mockito.InjectMockComponents;
import org.xwiki.test.junit5.mockito.MockComponent;

import com.xpn.xwiki.XWikiContext;
import com.xpn.xwiki.test.MockitoOldcore;
import com.xpn.xwiki.test.junit5.mockito.InjectMockitoOldcore;
import com.xpn.xwiki.test.junit5.mockito.OldcoreTest;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.when;

/**
 * Unit tests for {@link ShortcutLiveDataSource}, {@link CategoryLiveDataSource} and {@link LabelLiveDataSource}.
 *
 * @version $Id$
 */
@OldcoreTest
class CatalogLiveDataSourceTest
{
    private static final WikiReference WIKI = new WikiReference("xwiki");

    @InjectMockitoOldcore
    private MockitoOldcore oldcore;

    @InjectMockComponents
    private ShortcutLiveDataSource shortcuts;

    @InjectMockComponents
    private CategoryLiveDataSource categories;

    @InjectMockComponents
    private LabelLiveDataSource labels;

    @MockComponent
    private CatalogStore store;

    @MockComponent
    private ContextualAuthorizationManager authorization;

    @MockComponent
    private ContextualLocalizationManager localization;

    @BeforeEach
    void setUp() throws Exception
    {
        this.oldcore.getXWikiContext().setWikiId(WIKI.getName());
        when(this.authorization.hasAccess(Right.ADMIN, WIKI)).thenReturn(true);
        when(this.localization.getTranslationPlain(anyString(), any(Object[].class)))
            .thenAnswer(invocation -> "[" + invocation.getArgument(0) + "]");
        doAnswer(invocation -> "/admin?" + invocation.getArgument(2)).when(this.oldcore.getSpyXWiki())
            .getURL(any(DocumentReference.class), eq("admin"), anyString(), isNull(), any(XWikiContext.class));

        Shortcut ci = new Shortcut("ci", "CI <b>", "", "dev", URI.create("https://ci.example.org"),
            Optional.of("/logo\"ci.png"), true, false, true, "beta");
        Shortcut legacy = new Shortcut("legacy", "Legacy", "", "old", URI.create("https://legacy.example.org"),
            Optional.empty(), false, true);
        Shortcut orphan = new Shortcut("orphan", "Orphan", "", "missing", URI.create("https://orphan.example.org"),
            Optional.empty(), false, false);
        when(this.store.getCatalog(WIKI.getName())).thenReturn(new CatalogSnapshot(
            List.of(new Category("dev", "Development", 1, false), new Category("old", "Legacy", 2, true)),
            List.of(new Label("maintenance", "Maintenance", true), new Label("beta", "Beta", false)),
            List.of(ci, legacy, orphan)));
    }

    @Test
    void sourceIsItsOwnStores()
    {
        assertSame(this.shortcuts, this.shortcuts.getEntries());
        assertSame(this.shortcuts, this.shortcuts.getProperties());
    }

    @Test
    void shortcutEntries() throws Exception
    {
        LiveData liveData = this.shortcuts.get(new LiveDataQuery());

        assertEquals(3, liveData.getCount());
        Map<String, Object> ci = liveData.getEntries().get(0);
        assertEquals("ci", ci.get("id"));
        assertEquals("CI <b>", ci.get("name"));
        assertEquals("<img src=\"/logo&#34;ci.png\" alt=\"\" class=\"app-launcher-admin-logo\"/>", ci.get("logo"));
        assertEquals("/admin?editor=globaladmin&section=AppLauncher&appLauncherForm=shortcut&appLauncherId=ci",
            ci.get("editUrl"));
        assertEquals("Development", ci.get("category"));
        assertEquals("https://ci.example.org", ci.get("url"));
        assertEquals(true, ci.get("byDefault"));
        assertEquals(true, ci.get("recommended"));
        assertEquals("Beta", ci.get("tag"));
        assertEquals(false, ci.get("archived"));
        assertEquals("<button type=\"button\" class=\"btn btn-default btn-xs app-launcher-admin-action\" "
            + "data-app-launcher-action=\"archive\" data-app-launcher-type=\"shortcut\" data-app-launcher-id=\"ci\" "
            + "data-app-launcher-name=\"CI &#60;b&#62;\">[applauncher.administration.action.archive]</button> "
            + "<button type=\"button\" class=\"btn btn-default btn-xs app-launcher-admin-action\" "
            + "data-app-launcher-action=\"delete\" data-app-launcher-type=\"shortcut\" data-app-launcher-id=\"ci\" "
            + "data-app-launcher-name=\"CI &#60;b&#62;\">[applauncher.administration.action.delete]</button> ",
            ci.get("actions"));

        Map<String, Object> legacy = liveData.getEntries().get(1);
        assertEquals("", legacy.get("logo"));
        assertEquals("", legacy.get("tag"));
        assertEquals(true, legacy.get("archived"));
        assertEquals(true, ((String) legacy.get("actions")).contains("data-app-launcher-action=\"restore\""));
        // Unknown category: its identifier is displayed.
        assertEquals("missing", liveData.getEntries().get(2).get("category"));
    }

    @Test
    void getShortcutEntryById() throws Exception
    {
        assertEquals("legacy", this.shortcuts.getEntries().get("legacy").orElseThrow().get("id"));
        assertEquals(Optional.empty(), this.shortcuts.getEntries().get("unknown"));
    }

    @Test
    void shortcutPropertyDescriptors() throws Exception
    {
        List<LiveDataPropertyDescriptor> descriptors = List.copyOf(this.shortcuts.get());

        assertEquals(List.of("id", "logo", "name", "category", "url", "byDefault", "recommended", "tag", "archived",
            "editUrl", "actions"),
            descriptors.stream().map(LiveDataPropertyDescriptor::getId).toList());
        LiveDataPropertyDescriptor name = descriptors.get(2);
        assertEquals("[applauncher.administration.property.name]", name.getName());
        assertEquals("link", name.getDisplayer().getId());
        assertEquals("editUrl", name.getDisplayer().getParameters().get("propertyHref"));
        LiveDataPropertyDescriptor category = descriptors.get(3);
        assertEquals("list", category.getFilter().getId());
        assertEquals(List.of(Map.of("value", "Development", "label", "Development"),
            Map.of("value", "Legacy", "label", "Legacy")), category.getFilter().getParameters().get("options"));
        LiveDataPropertyDescriptor actions = descriptors.get(10);
        assertFalse(actions.isSortable());
        assertFalse(actions.isFilterable());
        assertFalse(descriptors.get(9).isVisible());
        assertEquals("[applauncher.administration.property.tag]", descriptors.get(7).getName());
        // The logo, the identifier and the URL are not displayed, to keep the table readable.
        assertEquals(List.of("name", "category", "tag", "byDefault", "recommended", "archived", "actions"),
            this.shortcuts.getDefaultProperties());
    }

    @Test
    void labelEntries() throws Exception
    {
        LiveData liveData = this.labels.get(new LiveDataQuery());

        assertEquals(2, liveData.getCount());
        Map<String, Object> beta = liveData.getEntries().get(0);
        assertEquals("beta", beta.get("id"));
        assertEquals("Beta", beta.get("text"));
        assertEquals(1L, beta.get("shortcuts"));
        assertEquals(false, beta.get("archived"));
        assertEquals("/admin?editor=globaladmin&section=AppLauncher&appLauncherForm=label&appLauncherId=beta",
            beta.get("editUrl"));
        assertEquals(true, ((String) beta.get("actions")).contains("data-app-launcher-type=\"label\""));
        Map<String, Object> maintenance = liveData.getEntries().get(1);
        assertEquals(0L, maintenance.get("shortcuts"));
        assertEquals(true, maintenance.get("archived"));
        assertEquals(true, ((String) maintenance.get("actions")).contains("data-app-launcher-action=\"restore\""));
        assertEquals(List.of("text", "id", "shortcuts", "archived", "actions"), this.labels.getDefaultProperties());
        assertEquals(6, this.labels.get().size());
    }

    @Test
    void categoryEntries() throws Exception
    {
        LiveData liveData = this.categories.get(new LiveDataQuery());

        assertEquals(2, liveData.getCount());
        Map<String, Object> dev = liveData.getEntries().get(0);
        assertEquals("dev", dev.get("id"));
        assertEquals("Development", dev.get("label"));
        assertEquals(1, dev.get("order"));
        assertEquals(1L, dev.get("shortcuts"));
        assertEquals(false, dev.get("archived"));
        assertEquals("/admin?editor=globaladmin&section=AppLauncher&appLauncherForm=category&appLauncherId=dev",
            dev.get("editUrl"));
        assertEquals(List.of("label", "id", "order", "shortcuts", "archived", "actions"),
            this.categories.getDefaultProperties());
        assertEquals(7, this.categories.get().size());
    }

    @Test
    void onlyAdministratorsCanListEntries()
    {
        when(this.authorization.hasAccess(Right.ADMIN, WIKI)).thenReturn(false);

        assertThrows(LiveDataException.class, () -> this.shortcuts.get(new LiveDataQuery()));
        assertThrows(LiveDataException.class, () -> this.categories.getEntries().get("dev"));
    }

    @Test
    void missingTranslation() throws Exception
    {
        when(this.localization.getTranslationPlain(anyString(), any(Object[].class))).thenReturn(null);

        assertEquals("applauncher.administration.property.id", this.categories.get().iterator().next().getName());
    }
}
