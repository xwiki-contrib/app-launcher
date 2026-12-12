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
package org.xwiki.contrib.applauncher.internal;

import java.net.URI;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.time.Instant;
import java.util.Date;
import org.xwiki.model.reference.DocumentReference;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.RegisterExtension;
import org.xwiki.contrib.applauncher.Category;
import org.xwiki.contrib.applauncher.Label;
import org.xwiki.contrib.applauncher.Shortcut;
import org.xwiki.query.Query;
import org.xwiki.query.QueryException;
import org.xwiki.query.QueryManager;
import org.xwiki.test.LogLevel;
import org.xwiki.test.junit5.LogCaptureExtension;
import org.xwiki.test.junit5.mockito.InjectMockComponents;
import org.xwiki.test.junit5.mockito.MockComponent;

import com.xpn.xwiki.XWikiException;
import com.xpn.xwiki.doc.XWikiDocument;
import com.xpn.xwiki.objects.BaseObject;
import com.xpn.xwiki.test.MockitoOldcore;
import com.xpn.xwiki.test.junit5.mockito.InjectMockitoOldcore;
import com.xpn.xwiki.test.junit5.mockito.OldcoreTest;
import com.xpn.xwiki.test.reference.ReferenceComponentList;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * Unit tests for {@link DefaultCatalogStore}.
 *
 * @version $Id$
 */
@OldcoreTest
@ReferenceComponentList
class DefaultCatalogStoreTest
{
    private static final String OTHER_WIKI = "otherwiki";

    @InjectMockitoOldcore
    private MockitoOldcore oldcore;

    @InjectMockComponents
    private DefaultCatalogStore store;

    @MockComponent
    private QueryManager queryManager;

    @MockComponent
    private IconUrlResolver iconUrlResolver;

    @RegisterExtension
    private LogCaptureExtension logCapture = new LogCaptureExtension(LogLevel.WARN);

    /**
     * Names of the data pages returned by the queries, per wiki and class.
     */
    private final Map<String, List<String>> queryResults = new HashMap<>();

    @BeforeEach
    void setUp() throws Exception
    {
        when(this.queryManager.createQuery(anyString(), eq(Query.XWQL))).thenAnswer(invocation -> {
            String statement = invocation.getArgument(0);
            String className = AppLauncherModel.CATEGORY_CLASS_NAME;
            if (statement.contains(AppLauncherModel.SHORTCUT_CLASS_NAME)) {
                className = AppLauncherModel.SHORTCUT_CLASS_NAME;
            } else if (statement.contains(AppLauncherModel.LABEL_CLASS_NAME)) {
                className = AppLauncherModel.LABEL_CLASS_NAME;
            }
            return mockQuery(className);
        });
        when(this.iconUrlResolver.resolve(anyString(), anyString())).thenReturn(Optional.empty());
    }

    @Test
    void readsCatalog() throws Exception
    {
        saveCategory(CatalogTestDocuments.WIKI, "ops", "Operations", 2, false);
        saveCategory(CatalogTestDocuments.WIKI, "dev", "Development", 1, false);
        XWikiDocument ci = CatalogTestDocuments.shortcutDocument(CatalogTestDocuments.WIKI, "ci", "CI", "dev",
            "https://ci.example.org");
        BaseObject ciObject = ci.getXObject(AppLauncherModel.SHORTCUT_CLASS);
        ciObject.setLargeStringValue(AppLauncherModel.SHORTCUT_DESCRIPTION, "Continuous integration");
        ciObject.setStringValue(AppLauncherModel.SHORTCUT_ICON, "ci.png");
        ciObject.setIntValue(AppLauncherModel.SHORTCUT_BY_DEFAULT, 1);
        ciObject.setIntValue(AppLauncherModel.SHORTCUT_RECOMMENDED, 1);
        save(ci, AppLauncherModel.SHORTCUT_CLASS_NAME);
        saveShortcut(CatalogTestDocuments.WIKI, "monitoring", "Monitoring", "ops", "https://monitoring.example.org");
        when(this.iconUrlResolver.resolve(CatalogTestDocuments.WIKI, "ci.png"))
            .thenReturn(Optional.of("/xwiki/bin/download/AppLauncher/Media/WebHome/ci.png"));

        CatalogSnapshot catalog = this.store.getCatalog(CatalogTestDocuments.WIKI);

        assertEquals(List.of(new Category("dev", "Development", 1, false), new Category("ops", "Operations", 2, false)),
            catalog.getCategories(true));
        assertEquals(List.of(new Shortcut("ci", "CI", "Continuous integration", "dev",
            URI.create("https://ci.example.org"), Optional.of("/xwiki/bin/download/AppLauncher/Media/WebHome/ci.png"),
            true, false, true), new Shortcut("monitoring", "Monitoring", "", "ops",
                URI.create("https://monitoring.example.org"), Optional.empty(), false, false)),
            catalog.getShortcuts(true));
    }

    @Test
    void readsLabelsAndTheLabelOfShortcuts() throws Exception
    {
        saveCategory(CatalogTestDocuments.WIKI, "dev", "Development", 1, false);
        save(CatalogTestDocuments.labelDocument(CatalogTestDocuments.WIKI, "maintenance", "Maintenance", true),
            AppLauncherModel.LABEL_CLASS_NAME);
        save(CatalogTestDocuments.labelDocument(CatalogTestDocuments.WIKI, "beta", " Beta ", false),
            AppLauncherModel.LABEL_CLASS_NAME);
        XWikiDocument ci = CatalogTestDocuments.shortcutDocument(CatalogTestDocuments.WIKI, "ci", "CI", "dev",
            "https://ci.example.org");
        ci.getXObject(AppLauncherModel.SHORTCUT_CLASS).setStringValue(AppLauncherModel.SHORTCUT_LABEL, " beta ");
        save(ci, AppLauncherModel.SHORTCUT_CLASS_NAME);
        saveShortcut(CatalogTestDocuments.WIKI, "git", "Git", "dev", "https://git.example.org");

        CatalogSnapshot catalog = this.store.getCatalog(CatalogTestDocuments.WIKI);

        assertEquals(List.of(new Label("beta", "Beta", false), new Label("maintenance", "Maintenance", true)),
            catalog.getLabels(true));
        assertEquals("beta", catalog.getShortcut("ci").orElseThrow().labelId());
        assertEquals("", catalog.getShortcut("git").orElseThrow().labelId());
    }

    @Test
    void skipsInvalidLabels() throws Exception
    {
        save(CatalogTestDocuments.labelDocument(CatalogTestDocuments.WIKI, "beta", "Beta", false),
            AppLauncherModel.LABEL_CLASS_NAME);
        save(CatalogTestDocuments.labelDocument(CatalogTestDocuments.WIKI, "Invalid", "Invalid identifier", false),
            AppLauncherModel.LABEL_CLASS_NAME);
        save(CatalogTestDocuments.labelDocument(CatalogTestDocuments.WIKI, "notext", " ", false),
            AppLauncherModel.LABEL_CLASS_NAME);

        CatalogSnapshot catalog = this.store.getCatalog(CatalogTestDocuments.WIKI);

        assertEquals(List.of("beta"), catalog.getLabels(true).stream().map(Label::id).toList());
        String warning = "Ignoring the App Launcher label [xwiki:AppLauncher.Data.Labels.%s]: invalid identifier or "
            + "missing text.";
        assertEquals(2, this.logCapture.size());
        assertEquals(String.format(warning, "Invalid"), this.logCapture.getMessage(0));
        assertEquals(String.format(warning, "notext"), this.logCapture.getMessage(1));
    }

    @Test
    void readsArchivedEntries() throws Exception
    {
        saveCategory(CatalogTestDocuments.WIKI, "old", "Legacy", 0, true);
        XWikiDocument legacy = CatalogTestDocuments.shortcutDocument(CatalogTestDocuments.WIKI, "legacy", "Legacy",
            "old", "https://legacy.example.org");
        legacy.getXObject(AppLauncherModel.SHORTCUT_CLASS).setIntValue(AppLauncherModel.ARCHIVED, 1);
        save(legacy, AppLauncherModel.SHORTCUT_CLASS_NAME);

        CatalogSnapshot catalog = this.store.getCatalog(CatalogTestDocuments.WIKI);

        assertTrue(catalog.getCategory("old").orElseThrow().archived());
        assertTrue(catalog.getShortcut("legacy").orElseThrow().archived());
        assertEquals(List.of(), catalog.getShortcuts(false));
    }

    @Test
    void skipsInvalidEntries() throws Exception
    {
        saveCategory(CatalogTestDocuments.WIKI, "dev", "Development", 1, false);
        saveCategory(CatalogTestDocuments.WIKI, "Invalid", "Invalid identifier", 2, false);
        saveCategory(CatalogTestDocuments.WIKI, "nolabel", " ", 3, false);
        saveShortcut(CatalogTestDocuments.WIKI, "ci", "CI", "dev", "https://ci.example.org");
        saveShortcut(CatalogTestDocuments.WIKI, "script", "Script", "dev", "javascript:alert(1)");
        saveShortcut(CatalogTestDocuments.WIKI, "noname", "", "dev", "https://noname.example.org");
        saveShortcut(CatalogTestDocuments.WIKI, "nocategory", "No category", "", "https://nocategory.example.org");
        saveShortcut(CatalogTestDocuments.WIKI, "x", "Too short identifier", "dev", "https://x.example.org");
        // A page listed by the query but holding no shortcut object.
        this.queryResults.computeIfAbsent(key(CatalogTestDocuments.WIKI, AppLauncherModel.SHORTCUT_CLASS_NAME),
            k -> new ArrayList<>()).add("missing");

        CatalogSnapshot catalog = this.store.getCatalog(CatalogTestDocuments.WIKI);

        assertEquals(List.of("dev"), catalog.getCategories(true).stream().map(Category::id).toList());
        assertEquals(List.of("ci"), catalog.getShortcuts(true).stream().map(Shortcut::id).toList());
        assertEquals(6, this.logCapture.size());
        String categoryWarning = "Ignoring the App Launcher category [xwiki:AppLauncher.Data.Categories.%s]: invalid "
            + "identifier or missing label.";
        String shortcutWarning = "Ignoring the App Launcher shortcut [xwiki:AppLauncher.Data.Shortcuts.%s]: invalid "
            + "identifier or URL, or missing name or category.";
        assertEquals(String.format(categoryWarning, "Invalid"), this.logCapture.getMessage(0));
        assertEquals(String.format(categoryWarning, "nolabel"), this.logCapture.getMessage(1));
        assertEquals(String.format(shortcutWarning, "script"), this.logCapture.getMessage(2));
        assertEquals(String.format(shortcutWarning, "noname"), this.logCapture.getMessage(3));
        assertEquals(String.format(shortcutWarning, "nocategory"), this.logCapture.getMessage(4));
        assertEquals(String.format(shortcutWarning, "x"), this.logCapture.getMessage(5));
    }

    @Test
    void cachesCatalogUntilInvalidated() throws Exception
    {
        saveShortcut(CatalogTestDocuments.WIKI, "ci", "CI", "dev", "https://ci.example.org");

        CatalogSnapshot first = this.store.getCatalog(CatalogTestDocuments.WIKI);
        assertSame(first, this.store.getCatalog(CatalogTestDocuments.WIKI));
        verify(this.queryManager, times(3)).createQuery(anyString(), eq(Query.XWQL));

        saveShortcut(CatalogTestDocuments.WIKI, "git", "Git", "dev", "https://git.example.org");
        assertEquals(1, this.store.getCatalog(CatalogTestDocuments.WIKI).getShortcuts(true).size());

        this.store.invalidate(CatalogTestDocuments.WIKI);

        assertEquals(2, this.store.getCatalog(CatalogTestDocuments.WIKI).getShortcuts(true).size());
        verify(this.queryManager, times(6)).createQuery(anyString(), eq(Query.XWQL));
    }

    @Test
    void keepsOneCatalogPerWiki() throws Exception
    {
        saveShortcut(CatalogTestDocuments.WIKI, "ci", "CI", "dev", "https://ci.example.org");
        saveShortcut(OTHER_WIKI, "git", "Git", "dev", "https://git.example.org");

        assertEquals("ci", this.store.getCatalog(CatalogTestDocuments.WIKI).getShortcuts(true).get(0).id());
        assertEquals("git", this.store.getCatalog(OTHER_WIKI).getShortcuts(true).get(0).id());

        this.store.invalidate(OTHER_WIKI);
        this.store.getCatalog(CatalogTestDocuments.WIKI);
        this.store.getCatalog(OTHER_WIKI);

        // 3 queries per load: both wikis loaded once, then only the other wiki reloaded.
        verify(this.queryManager, times(9)).createQuery(anyString(), eq(Query.XWQL));
    }

    @Test
    void doesNotCacheCatalogWhenReadingFails() throws Exception
    {
        when(this.queryManager.createQuery(anyString(), eq(Query.XWQL))).thenThrow(new QueryException("error",
            null, null));

        assertSame(CatalogSnapshot.EMPTY, this.store.getCatalog(CatalogTestDocuments.WIKI));
        assertSame(CatalogSnapshot.EMPTY, this.store.getCatalog(CatalogTestDocuments.WIKI));

        verify(this.queryManager, times(2)).createQuery(anyString(), eq(Query.XWQL));
        assertEquals("Failed to read the App Launcher catalog of wiki [xwiki].", this.logCapture.getMessage(0));
        assertEquals("Failed to read the App Launcher catalog of wiki [xwiki].", this.logCapture.getMessage(1));
    }

    private Query mockQuery(String className) throws QueryException
    {
        Query query = mock(Query.class);
        String[] wiki = new String[1];
        when(query.setWiki(anyString())).thenAnswer(invocation -> {
            wiki[0] = invocation.getArgument(0);
            return query;
        });
        when(query.bindValue(anyString(), org.mockito.ArgumentMatchers.any())).thenReturn(query);
        when(query.execute()).thenAnswer(
            invocation -> new ArrayList<>(this.queryResults.getOrDefault(key(wiki[0], className), List.of())));
        return query;
    }

    private void saveCategory(String wiki, String id, String label, int order, boolean archived)
        throws XWikiException
    {
        save(CatalogTestDocuments.categoryDocument(wiki, id, label, order, archived),
            AppLauncherModel.CATEGORY_CLASS_NAME);
    }

    private void saveShortcut(String wiki, String id, String name, String categoryId, String url)
        throws XWikiException
    {
        save(CatalogTestDocuments.shortcutDocument(wiki, id, name, categoryId, url),
            AppLauncherModel.SHORTCUT_CLASS_NAME);
    }

    private void save(XWikiDocument document, String className) throws XWikiException
    {
        this.oldcore.getSpyXWiki().saveDocument(document, this.oldcore.getXWikiContext());
        String wiki = document.getDocumentReference().getWikiReference().getName();
        this.queryResults.computeIfAbsent(key(wiki, className), k -> new ArrayList<>())
            .add(document.getDocumentReference().getName());
    }

    private static String key(String wiki, String className)
    {
        return wiki + ':' + className;
    }

    @Test
    void readsCreationDateOfShortcuts() throws Exception
    {
        saveCategory(CatalogTestDocuments.WIKI, "dev", "Development", 1, false);
        XWikiDocument ci = CatalogTestDocuments.shortcutDocument(CatalogTestDocuments.WIKI, "ci", "CI", "dev",
            "https://ci.example.org");
        Instant date = Instant.parse("2026-12-09T10:00:00Z");
        ci.getXObject(AppLauncherModel.SHORTCUT_CLASS).setDateValue(AppLauncherModel.SHORTCUT_CREATION_DATE,
            Date.from(date));
        save(ci, AppLauncherModel.SHORTCUT_CLASS_NAME);
        saveShortcut(CatalogTestDocuments.WIKI, "git", "Git", "dev", "https://git.example.org");

        CatalogSnapshot catalog = this.store.getCatalog(CatalogTestDocuments.WIKI);

        assertEquals(Optional.of(date), catalog.getShortcut("ci").orElseThrow().creationDate());
        assertEquals(Optional.empty(), catalog.getShortcut("git").orElseThrow().creationDate());
    }

    @Test
    void readsTheDurationOfTheAnnouncementOfNewShortcuts() throws Exception
    {
        assertEquals(AppLauncherModel.DEFAULT_NEW_DURATION, this.store.getCatalog(CatalogTestDocuments.WIKI).newDuration());

        assertEquals(30, readNewDuration(30));
        assertEquals(0, readNewDuration(0));
        assertEquals(AppLauncherModel.MAX_NEW_DURATION, readNewDuration(AppLauncherModel.MAX_NEW_DURATION));
        assertEquals(AppLauncherModel.DEFAULT_NEW_DURATION, readNewDuration(-3));
        assertEquals(AppLauncherModel.DEFAULT_NEW_DURATION, readNewDuration(AppLauncherModel.MAX_NEW_DURATION + 1));
    }

    @Test
    void usesTheDefaultDurationWhenItIsNotSet() throws Exception
    {
        XWikiDocument settings = new XWikiDocument(
            new DocumentReference(CatalogTestDocuments.WIKI, AppLauncherModel.DATA_SPACE, "Settings"));
        settings.addXObject(CatalogTestDocuments.newObject(AppLauncherModel.SETTINGS_CLASS));
        this.oldcore.getSpyXWiki().saveDocument(settings, this.oldcore.getXWikiContext());

        assertEquals(AppLauncherModel.DEFAULT_NEW_DURATION, this.store.getCatalog(CatalogTestDocuments.WIKI).newDuration());
    }

    private int readNewDuration(int days) throws Exception
    {
        XWikiDocument settings = new XWikiDocument(
            new DocumentReference(CatalogTestDocuments.WIKI, AppLauncherModel.DATA_SPACE, "Settings"));
        BaseObject object = CatalogTestDocuments.newObject(AppLauncherModel.SETTINGS_CLASS);
        object.setIntValue(AppLauncherModel.SETTINGS_NEW_DURATION, days);
        settings.addXObject(object);
        this.oldcore.getSpyXWiki().saveDocument(settings, this.oldcore.getXWikiContext());
        this.store.invalidate(CatalogTestDocuments.WIKI);
        return this.store.getCatalog(CatalogTestDocuments.WIKI).newDuration();
    }
}
