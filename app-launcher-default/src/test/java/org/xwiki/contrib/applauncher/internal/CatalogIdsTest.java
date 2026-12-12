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

import java.util.Set;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Unit tests for {@link CatalogIds}.
 *
 * @version $Id$
 */
class CatalogIdsTest
{
    @ParameterizedTest
    @CsvSource({ "CI,ci", "Outils Développement !,outils-developpement", "  Git   Lab  ,git-lab",
        "Ça_marche.bien,ca-marche-bien", "--ab--,ab", "Œuvre 2,uvre-2", "R2-D2,r2-d2" })
    void fromName(String name, String expected)
    {
        assertEquals(expected, CatalogIds.fromName(name));
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = { "a", "!!!", "日本", " - " })
    void fromNameWithoutEnoughCharacters(String name)
    {
        assertEquals("", CatalogIds.fromName(name));
    }

    @Test
    void fromNameIsTruncated()
    {
        String id = CatalogIds.fromName("a".repeat(49) + " b");

        assertEquals("a".repeat(49), id);
        assertTrue(AppLauncherModel.ID_PATTERN.matcher(CatalogIds.fromName("x".repeat(80))).matches());
    }

    @Test
    void makeUnique()
    {
        assertEquals("ci", CatalogIds.makeUnique("ci", Set.of("git")::contains));
        assertEquals("ci-2", CatalogIds.makeUnique("ci", Set.of("ci")::contains));
        assertEquals("ci-3", CatalogIds.makeUnique("ci", Set.of("ci", "ci-2")::contains));
        assertEquals("", CatalogIds.makeUnique("", id -> true));
    }

    @Test
    void makeUniqueKeepsMaximumLength()
    {
        String id = "a".repeat(48) + "-b";

        String unique = CatalogIds.makeUnique(id, Set.of(id)::contains);

        assertEquals("a".repeat(48) + "-2", unique);
        assertTrue(AppLauncherModel.ID_PATTERN.matcher(unique).matches());
    }
}
