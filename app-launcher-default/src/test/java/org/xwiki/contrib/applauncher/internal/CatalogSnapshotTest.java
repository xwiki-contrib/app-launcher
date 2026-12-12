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
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.Test;
import org.xwiki.contrib.applauncher.Category;
import org.xwiki.contrib.applauncher.Label;
import org.xwiki.contrib.applauncher.Shortcut;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * Unit tests for {@link CatalogSnapshot}.
 *
 * @version $Id$
 */
class CatalogSnapshotTest
{
    private static final Category DEV = new Category("dev", "Development", 1, false);

    private static final Category OPS = new Category("ops", "Operations", 2, false);

    private static final Category OLD = new Category("old", "Legacy", 0, true);

    private final CatalogSnapshot catalog = new CatalogSnapshot(List.of(OPS, DEV, OLD),
        List.of(shortcut("monitoring", "Monitoring", "ops", false, false),
            shortcut("git", "git", "dev", true, false),
            shortcut("ci", "CI", "dev", false, false),
            shortcut("wiki", "Wiki", "unknown", false, false),
            shortcut("legacy", "Legacy tool", "old", true, true)));

    @Test
    void categoriesAreSortedByOrderThenLabel()
    {
        Category sameOrder = new Category("another", "Another", 1, false);
        CatalogSnapshot snapshot = new CatalogSnapshot(List.of(OPS, DEV, sameOrder, OLD), List.of());

        assertEquals(List.of(OLD, sameOrder, DEV, OPS), snapshot.getCategories(true));
        assertEquals(List.of(sameOrder, DEV, OPS), snapshot.getCategories(false));
    }

    @Test
    void shortcutsAreInCatalogOrder()
    {
        // Category order first (old, dev, ops), then name ignoring case; unknown categories come last.
        assertEquals(List.of("legacy", "ci", "git", "monitoring", "wiki"), ids(this.catalog.getShortcuts(true)));
        assertEquals(List.of("ci", "git", "monitoring", "wiki"), ids(this.catalog.getShortcuts(false)));
    }

    @Test
    void getShortcutIncludesArchived()
    {
        assertEquals("legacy", this.catalog.getShortcut("legacy").map(Shortcut::id).orElseThrow());
        assertEquals(Optional.empty(), this.catalog.getShortcut("missing"));
    }

    @Test
    void getCategory()
    {
        assertEquals(Optional.of(OLD), this.catalog.getCategory("old"));
        assertEquals(Optional.empty(), this.catalog.getCategory("missing"));
    }

    @Test
    void defaultShortcutsExcludeArchived()
    {
        assertEquals(List.of("git"), ids(this.catalog.getDefaultShortcuts()));
    }

    @Test
    void countActiveShortcuts()
    {
        assertEquals(2, this.catalog.countActiveShortcuts("dev"));
        assertEquals(0, this.catalog.countActiveShortcuts("old"));
        assertEquals(0, this.catalog.countActiveShortcuts("missing"));
    }

    @Test
    void labelsAreSortedByTextThenIdentifier()
    {
        Label beta = new Label("beta", "Beta", false);
        Label alpha = new Label("alpha-2", "alpha", false);
        Label sameText = new Label("alpha-1", "Alpha", true);
        CatalogSnapshot snapshot = new CatalogSnapshot(List.of(), List.of(beta, alpha, sameText), List.of());

        assertEquals(List.of(sameText, alpha, beta), snapshot.getLabels(true));
        assertEquals(List.of(alpha, beta), snapshot.getLabels(false));
    }

    @Test
    void getLabelIncludesArchived()
    {
        Label old = new Label("old", "Old", true);
        CatalogSnapshot snapshot = new CatalogSnapshot(List.of(), List.of(old), List.of());

        assertEquals(Optional.of(old), snapshot.getLabel("old"));
        assertEquals(Optional.empty(), snapshot.getLabel("missing"));
    }

    @Test
    void countActiveShortcutsWithLabel()
    {
        CatalogSnapshot snapshot = new CatalogSnapshot(List.of(DEV), List.of(new Label("beta", "Beta", false)),
            List.of(labeled("ci", "beta", false), labeled("git", "beta", false), labeled("old", "beta", true),
                labeled("wiki", "", false)));

        assertEquals(2, snapshot.countActiveShortcutsWithLabel("beta"));
        assertEquals(0, snapshot.countActiveShortcutsWithLabel("missing"));
    }

    @Test
    void catalogWithoutLabels()
    {
        assertEquals(List.of(), this.catalog.getLabels(true));
    }

    @Test
    void emptyCatalog()
    {
        assertEquals(List.of(), CatalogSnapshot.EMPTY.getCategories(true));
        assertEquals(List.of(), CatalogSnapshot.EMPTY.getLabels(true));
        assertEquals(List.of(), CatalogSnapshot.EMPTY.getShortcuts(true));
    }

    static Shortcut shortcut(String id, String name, String categoryId, boolean byDefault, boolean archived)
    {
        return new Shortcut(id, name, "", categoryId, URI.create("https://" + id + ".example.org"),
            Optional.empty(), byDefault, archived);
    }

    static Shortcut labeled(String id, String labelId, boolean archived)
    {
        return new Shortcut(id, id, "", "dev", URI.create("https://" + id + ".example.org"), Optional.empty(),
            false, archived, false, labelId);
    }

    private static List<String> ids(List<Shortcut> shortcuts)
    {
        return shortcuts.stream().map(Shortcut::id).toList();
    }

    @Test
    void newShortcutsAreAnnouncedDuringTheConfiguredDuration()
    {
        Instant now = Instant.parse("2026-12-09T12:00:00Z");
        CatalogSnapshot catalog = new CatalogSnapshot(List.of(), List.of(), List.of(), 14);

        assertEquals(true, catalog.isNew(created(now.minus(Duration.ofDays(13))), now));
        assertEquals(false, catalog.isNew(created(now.minus(Duration.ofDays(14))), now));
        assertEquals(false, catalog.isNew(created(now.minus(Duration.ofDays(30))), now));
        assertEquals(false, catalog.isNew(shortcut("old", "Old", "dev", false, false), now));
    }

    @Test
    void nothingIsNewWhenTheDurationIsZero()
    {
        Instant now = Instant.parse("2026-12-09T12:00:00Z");
        CatalogSnapshot catalog = new CatalogSnapshot(List.of(), List.of(), List.of(), 0);

        assertEquals(false, catalog.isNew(created(now), now));
    }

    @Test
    void defaultDuration()
    {
        assertEquals(AppLauncherModel.DEFAULT_NEW_DURATION, new CatalogSnapshot(List.of(), List.of()).newDuration());
        assertEquals(AppLauncherModel.DEFAULT_NEW_DURATION, CatalogSnapshot.EMPTY.newDuration());
    }

    private static Shortcut created(Instant date)
    {
        return new Shortcut("new", "New", "", "dev", URI.create("https://new.example.org"), Optional.empty(), false,
            false, false, "", Optional.of(date));
    }
}
