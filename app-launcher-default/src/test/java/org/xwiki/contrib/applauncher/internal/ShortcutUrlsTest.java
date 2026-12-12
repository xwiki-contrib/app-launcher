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
import java.util.Optional;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * Unit tests for {@link ShortcutUrls}.
 *
 * @version $Id$
 */
class ShortcutUrlsTest
{
    @ParameterizedTest
    @ValueSource(strings = { "http://ci.example.org", "https://ci.example.org/path?query=1#anchor",
        "HTTPS://CI.EXAMPLE.ORG", "https://ci.example.org:8443/" })
    void acceptsAbsoluteHttpUrls(String url)
    {
        assertEquals(Optional.empty(), ShortcutUrls.check(url));
        assertEquals(Optional.of(URI.create(url)), ShortcutUrls.parse(url));
    }

    @ParameterizedTest
    @ValueSource(strings = { "javascript:alert(1)", "JavaScript:alert(1)", "data:text/html,<script>alert(1)</script>",
        "ftp://files.example.org", "file:///etc/passwd", "/relative/path", "ci.example.org", "//ci.example.org",
        "http:ci.example.org", "https://", "https://exa mple.org" })
    void rejectsInvalidUrls(String url)
    {
        assertEquals(Optional.of(CatalogError.of("applauncher.validation.shortcut.url.invalid", url)),
            ShortcutUrls.check(url));
        assertEquals(Optional.empty(), ShortcutUrls.parse(url));
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = { "  " })
    void rejectsMissingUrl(String url)
    {
        assertEquals(Optional.of(CatalogError.of("applauncher.validation.shortcut.url.missing")),
            ShortcutUrls.check(url));
    }

    @Test
    void rejectsCredentials()
    {
        assertEquals(Optional.of(CatalogError.of("applauncher.validation.shortcut.url.credentials")),
            ShortcutUrls.check("https://user:pass@ci.example.org"));
        assertEquals(Optional.of(CatalogError.of("applauncher.validation.shortcut.url.credentials")),
            ShortcutUrls.check("https://user@ci.example.org"));
    }

    @Test
    void rejectsTooLongUrl()
    {
        String prefix = "https://ci.example.org/";
        String maxUrl = prefix + "a".repeat(ShortcutUrls.MAX_LENGTH - prefix.length());

        assertEquals(Optional.empty(), ShortcutUrls.check(maxUrl));
        assertEquals(Optional.of(CatalogError.of("applauncher.validation.shortcut.url.tooLong", 2048)),
            ShortcutUrls.check(maxUrl + "a"));
    }
}
