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
package org.xwiki.contrib.applauncher;

import java.net.URI;
import java.time.Instant;
import java.util.Optional;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

/**
 * Unit tests for {@link Shortcut}.
 *
 * @version $Id$
 */
class ShortcutTest
{
    private static final URI URL = URI.create("https://ci.example.org");

    @Test
    void createWithAllFields()
    {
        Shortcut shortcut =
            new Shortcut("ci", "CI", "Continuous integration", "dev", URL, Optional.of("/icon.png"), true, false, true);

        assertEquals("ci", shortcut.id());
        assertEquals("CI", shortcut.name());
        assertEquals("Continuous integration", shortcut.description());
        assertEquals("dev", shortcut.categoryId());
        assertEquals(URL, shortcut.url());
        assertEquals(Optional.of("/icon.png"), shortcut.iconUrl());
        assertEquals(true, shortcut.byDefault());
        assertEquals(false, shortcut.archived());
        assertEquals(true, shortcut.recommended());
    }

    @Test
    void labelId()
    {
        Shortcut labeled = new Shortcut("ci", "CI", "", "dev", URL, Optional.empty(), false, false, false, "beta");
        Shortcut notLabeled = new Shortcut("ci", "CI", "", "dev", URL, Optional.empty(), false, false, true);
        Shortcut nullLabel = new Shortcut("ci", "CI", "", "dev", URL, Optional.empty(), false, false, false, null);

        assertEquals("beta", labeled.labelId());
        assertEquals("", notLabeled.labelId());
        assertEquals("", nullLabel.labelId());
        assertEquals(true, notLabeled.recommended());
    }

    @Test
    void notRecommendedByDefault()
    {
        Shortcut shortcut = new Shortcut("ci", "CI", "", "dev", URL, Optional.empty(), false, false);

        assertEquals(false, shortcut.recommended());
    }

    @Test
    void nullDescriptionBecomesEmpty()
    {
        Shortcut shortcut = new Shortcut("ci", "CI", null, "dev", URL, Optional.empty(), false, false);

        assertEquals("", shortcut.description());
    }

    @Test
    void rejectsMissingMandatoryFields()
    {
        Optional<String> noIcon = Optional.empty();
        assertThrows(NullPointerException.class,
            () -> new Shortcut(null, "CI", "", "dev", URL, noIcon, false, false));
        assertThrows(NullPointerException.class,
            () -> new Shortcut("ci", null, "", "dev", URL, noIcon, false, false));
        assertThrows(NullPointerException.class,
            () -> new Shortcut("ci", "CI", "", null, URL, noIcon, false, false));
        assertThrows(NullPointerException.class,
            () -> new Shortcut("ci", "CI", "", "dev", null, noIcon, false, false));
        assertThrows(NullPointerException.class,
            () -> new Shortcut("ci", "CI", "", "dev", URL, null, false, false));
    }

    @Test
    void creationDate()
    {
        Instant date = Instant.parse("2026-12-09T10:00:00Z");
        Shortcut dated = new Shortcut("ci", "CI", "", "dev", URL, Optional.empty(), false, false, false, "",
            Optional.of(date));
        Shortcut undated = new Shortcut("ci", "CI", "", "dev", URL, Optional.empty(), false, false, false, "beta");
        Shortcut notLabeled = new Shortcut("ci", "CI", "", "dev", URL, Optional.empty(), false, false);

        assertEquals(Optional.of(date), dated.creationDate());
        assertEquals(Optional.empty(), undated.creationDate());
        assertEquals(Optional.empty(), notLabeled.creationDate());
    }

    @Test
    void rejectsMissingCreationDate()
    {
        Optional<String> noIcon = Optional.empty();
        assertThrows(NullPointerException.class,
            () -> new Shortcut("ci", "CI", "", "dev", URL, noIcon, false, false, false, "", null));
    }
}
