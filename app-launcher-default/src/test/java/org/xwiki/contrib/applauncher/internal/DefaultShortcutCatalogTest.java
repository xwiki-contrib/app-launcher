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

import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.xwiki.contrib.applauncher.Category;
import org.xwiki.contrib.applauncher.Label;
import org.xwiki.contrib.applauncher.Shortcut;
import org.xwiki.test.junit5.mockito.InjectMockComponents;
import org.xwiki.test.junit5.mockito.MockComponent;

import com.xpn.xwiki.test.MockitoOldcore;
import com.xpn.xwiki.test.junit5.mockito.InjectMockitoOldcore;
import com.xpn.xwiki.test.junit5.mockito.OldcoreTest;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.when;

/**
 * Unit tests for {@link DefaultShortcutCatalog}.
 *
 * @version $Id$
 */
@OldcoreTest
class DefaultShortcutCatalogTest
{
    private static final Category DEV = new Category("dev", "Development", 1, false);

    private static final Category OLD = new Category("old", "Legacy", 2, true);

    private static final Label BETA = new Label("beta", "Beta", false);

    private static final Label DEPRECATED = new Label("deprecated", "Deprecated", true);

    private static final Shortcut CI = CatalogSnapshotTest.shortcut("ci", "CI", "dev", true, false);

    private static final Shortcut GIT = CatalogSnapshotTest.shortcut("git", "Git", "dev", false, false);

    private static final Shortcut LEGACY = CatalogSnapshotTest.shortcut("legacy", "Legacy", "old", true, true);

    @InjectMockitoOldcore
    private MockitoOldcore oldcore;

    @InjectMockComponents
    private DefaultShortcutCatalog catalog;

    @MockComponent
    private CatalogStore store;

    @BeforeEach
    void setUp()
    {
        this.oldcore.getXWikiContext().setWikiId("subwiki");
        when(this.store.getCatalog("subwiki"))
            .thenReturn(new CatalogSnapshot(List.of(DEV, OLD), List.of(BETA, DEPRECATED), List.of(CI, GIT, LEGACY)));
    }

    @Test
    void readsCatalogOfCurrentWiki()
    {
        assertEquals(List.of(DEV, OLD), this.catalog.getCategories(true));
        assertEquals(List.of(DEV), this.catalog.getCategories(false));
        assertEquals(List.of(CI, GIT, LEGACY), this.catalog.getShortcuts(true));
        assertEquals(List.of(CI, GIT), this.catalog.getShortcuts(false));
        assertEquals(LEGACY, this.catalog.getShortcut("legacy").orElseThrow());
        assertEquals(List.of(CI), this.catalog.getDefaultShortcuts());
    }

    @Test
    void readsLabelsOfCurrentWiki()
    {
        assertEquals(List.of(BETA, DEPRECATED), this.catalog.getLabels(true));
        assertEquals(List.of(BETA), this.catalog.getLabels(false));
        assertEquals(DEPRECATED, this.catalog.getLabel("deprecated").orElseThrow());
        assertEquals(Optional.empty(), this.catalog.getLabel("missing"));
    }

    @Test
    void newShortcutsAreDetected()
    {
        Shortcut recent = new Shortcut("new", "New", "", "dev", java.net.URI.create("https://new.example.org"),
            Optional.empty(), false, false, false, "", Optional.of(java.time.Instant.now()));

        assertEquals(true, this.catalog.isNew(recent));
        assertEquals(false, this.catalog.isNew(CI));
    }
}
