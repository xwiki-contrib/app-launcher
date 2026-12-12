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

import java.util.Optional;

import org.junit.jupiter.api.Test;
import org.xwiki.contrib.applauncher.Shortcut;
import org.xwiki.contrib.applauncher.ShortcutCatalog;
import org.xwiki.test.junit5.mockito.ComponentTest;
import org.xwiki.test.junit5.mockito.InjectMockComponents;
import org.xwiki.test.junit5.mockito.MockComponent;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.when;

/**
 * Unit tests for {@link AppShortcutSource}.
 *
 * @version $Id$
 */
@ComponentTest
class AppShortcutSourceTest
{
    private static final Shortcut CI = CatalogSnapshotTest.shortcut("ci", "CI", "dev", false, false);

    private static final Shortcut LEGACY = CatalogSnapshotTest.shortcut("legacy", "Legacy", "dev", false, true);

    @InjectMockComponents
    private AppShortcutSource source;

    @MockComponent
    private ShortcutCatalog catalog;

    @Test
    void resolvesShortcutsThatAreNotArchived()
    {
        when(this.catalog.getShortcut("ci")).thenReturn(Optional.of(CI));
        when(this.catalog.getShortcut("legacy")).thenReturn(Optional.of(LEGACY));
        when(this.catalog.getShortcut("unknown")).thenReturn(Optional.empty());

        assertEquals(Optional.of(CI), this.source.resolve("ci", null));
        assertEquals(Optional.empty(), this.source.resolve("legacy", null));
        assertEquals(Optional.empty(), this.source.resolve("unknown", null));
    }
}
