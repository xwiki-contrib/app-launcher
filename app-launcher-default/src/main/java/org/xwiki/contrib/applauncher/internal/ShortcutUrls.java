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
import java.net.URISyntaxException;
import java.util.Locale;
import java.util.Optional;
import java.util.Set;

import org.apache.commons.lang3.StringUtils;

/**
 * Rules applying to the address of a shortcut: absolute {@code http} or {@code https} URL with a host, without user
 * information, 2048 characters at most.
 *
 * @version $Id$
 * @since 1.0.0
 */
public final class ShortcutUrls
{
    /**
     * Maximum length of a shortcut URL.
     */
    public static final int MAX_LENGTH = 2048;

    private static final Set<String> ALLOWED_SCHEMES = Set.of("http", "https");

    private ShortcutUrls()
    {
        // Static helpers only.
    }

    /**
     * @param value the URL entered by the administrator
     * @return the broken rule, or an empty optional if the URL is valid
     */
    public static Optional<CatalogError> check(String value)
    {
        CatalogError error = null;
        if (StringUtils.isBlank(value)) {
            error = CatalogError.of("applauncher.validation.shortcut.url.missing");
        } else if (value.length() > MAX_LENGTH) {
            error = CatalogError.of("applauncher.validation.shortcut.url.tooLong", MAX_LENGTH);
        } else {
            Optional<URI> uri = toURI(value);
            if (uri.isEmpty() || !uri.get().isAbsolute()
                || !ALLOWED_SCHEMES.contains(uri.get().getScheme().toLowerCase(Locale.ROOT))
                || StringUtils.isEmpty(uri.get().getHost())) {
                error = CatalogError.of("applauncher.validation.shortcut.url.invalid", value);
            } else if (uri.get().getRawUserInfo() != null) {
                error = CatalogError.of("applauncher.validation.shortcut.url.credentials");
            }
        }
        return Optional.ofNullable(error);
    }

    private static Optional<URI> toURI(String value)
    {
        try {
            return Optional.of(new URI(value));
        } catch (URISyntaxException e) {
            return Optional.empty();
        }
    }

    /**
     * @param value a URL read from the catalog data
     * @return the URL if it is valid, an empty optional otherwise
     */
    public static Optional<URI> parse(String value)
    {
        if (check(value).isPresent()) {
            return Optional.empty();
        }
        return Optional.of(URI.create(value));
    }
}
