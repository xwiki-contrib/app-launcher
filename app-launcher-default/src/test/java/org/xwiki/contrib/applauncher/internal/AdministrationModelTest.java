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

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Unit tests for the values exchanged with {@link CatalogAdministration}: {@link ShortcutInput},
 * {@link CategoryInput}, {@link LogoInput}, {@link AdministrationResult} and {@link CatalogEntryType}.
 *
 * @version $Id$
 */
class AdministrationModelTest
{
    @Test
    void shortcutInputIsTrimmed()
    {
        ShortcutInput input = new ShortcutInput(" ci ", " CI ", null, " dev ", " https://ci.example.org ", true, false);

        assertEquals(new ShortcutInput("ci", "CI", "", "dev", "https://ci.example.org", true, false), input);
    }

    @Test
    void categoryInputIsTrimmed()
    {
        assertEquals(new CategoryInput("", "Development", 1, true), new CategoryInput(null, " Development ", 1, true));
    }

    @Test
    void logoInputCopiesContent()
    {
        byte[] content = { 1, 2, 3 };
        LogoInput logo = new LogoInput("ci.png", content);
        content[0] = 9;

        assertArrayEquals(new byte[] { 1, 2, 3 }, logo.content());
        logo.content()[1] = 9;
        assertArrayEquals(new byte[] { 1, 2, 3 }, logo.content());
    }

    /**
     * Regression test: two identical logos were different, the record comparing the references of their arrays.
     */
    @Test
    void logoInputComparesTheContent()
    {
        LogoInput logo = new LogoInput("ci.png", new byte[] { 1, 2, 3 });
        LogoInput same = new LogoInput("ci.png", new byte[] { 1, 2, 3 });

        assertEquals(logo, same);
        assertEquals(logo.hashCode(), same.hashCode());
        assertNotEquals(logo, new LogoInput("ci.png", new byte[] { 1, 2, 4 }));
        assertNotEquals(logo, new LogoInput("wiki.png", new byte[] { 1, 2, 3 }));
        assertNotEquals(logo, new Object());
        // The content is binary and may be large: only its size is useful in a log.
        assertEquals("LogoInput[fileName=ci.png, content=3 bytes]", logo.toString());
    }

    @Test
    void administrationResult()
    {
        assertTrue(AdministrationResult.SUCCESS.isSuccess());

        AdministrationResult failure = AdministrationResult.failure(CatalogError.of("key", 1));

        assertFalse(failure.isSuccess());
        assertEquals(List.of(CatalogError.of("key", 1)), failure.errors());
    }

    @Test
    void catalogEntryType()
    {
        assertEquals("shortcut", CatalogEntryType.SHORTCUT.getName());
        assertEquals(AppLauncherModel.CATEGORIES_SPACE, CatalogEntryType.CATEGORY.getSpace());
        assertEquals(AppLauncherModel.SHORTCUT_CLASS, CatalogEntryType.SHORTCUT.getClassReference());
        assertEquals(Optional.of(CatalogEntryType.CATEGORY), CatalogEntryType.fromName("category"));
        assertEquals(Optional.empty(), CatalogEntryType.fromName("CATEGORY"));
        assertEquals(Optional.empty(), CatalogEntryType.fromName(null));
    }
}
