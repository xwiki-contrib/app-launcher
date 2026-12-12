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

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

/**
 * Unit tests for {@link ShortcutReference}.
 *
 * @version $Id$
 */
class ShortcutReferenceTest
{
    @Test
    void parse()
    {
        ShortcutReference reference = ShortcutReference.parse("app:ci");

        assertEquals("app", reference.source());
        assertEquals("ci", reference.id());
    }

    @ParameterizedTest
    @ValueSource(strings = { "app:ci", "app:example-wiki", "perso:3", "app:a1-b2-c3",
        "app:abcdefghijklmnopqrstuvwxyz0123456789-abcdefghijklm" })
    void parseAndSerializeRoundTrip(String value)
    {
        assertEquals(value, ShortcutReference.parse(value).serialize());
    }

    @Test
    void serialize()
    {
        assertEquals("app:git", new ShortcutReference("app", "git").serialize());
    }

    @Test
    void toStringIsSerializedForm()
    {
        assertEquals("app:git", new ShortcutReference("app", "git").toString());
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = { "ci", ":", "app:", ":ci", "app:ci:extra", "App:ci", "app:CI", "app:my ci", "app: ci",
        "app:ci ", "app:café", "app:my_ci", "app:my.ci", "app:<script>",
        "app:abcdefghijklmnopqrstuvwxyz0123456789-abcdefghijklmn" })
    void parseRejectsInvalidValue(String value)
    {
        assertThrows(IllegalArgumentException.class, () -> ShortcutReference.parse(value));
    }

    @Test
    void constructorRejectsNullParts()
    {
        assertThrows(IllegalArgumentException.class, () -> new ShortcutReference(null, "ci"));
        assertThrows(IllegalArgumentException.class, () -> new ShortcutReference("app", null));
    }

    @Test
    void equality()
    {
        assertEquals(new ShortcutReference("app", "ci"), ShortcutReference.parse("app:ci"));
        assertEquals(new ShortcutReference("app", "ci").hashCode(), ShortcutReference.parse("app:ci").hashCode());
        assertNotEquals(new ShortcutReference("app", "ci"), new ShortcutReference("perso", "ci"));
    }
}
