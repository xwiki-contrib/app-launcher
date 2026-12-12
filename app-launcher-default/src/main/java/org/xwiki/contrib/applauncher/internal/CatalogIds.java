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

import java.text.Normalizer;
import java.util.Locale;
import java.util.function.Predicate;

import org.apache.commons.lang3.StringUtils;

/**
 * Proposes catalog identifiers ({@code [a-z0-9-]}, 2 to 50 characters) from displayed names.
 *
 * @version $Id$
 * @since 1.0.0
 */
public final class CatalogIds
{
    /**
     * Maximum length of an identifier.
     */
    public static final int MAX_LENGTH = 50;

    private static final int MIN_LENGTH = 2;

    private static final String SEPARATOR = "-";

    private CatalogIds()
    {
        // Static helpers only.
    }

    /**
     * Converts a name into an identifier: accents removed, lowercase, other characters replaced by hyphens.
     *
     * @param name a displayed name, for example {@code Outils Développement !}
     * @return the identifier, for example {@code outils-developpement}, or an empty string if the name doesn't
     *     contain enough letters or digits
     */
    public static String fromName(String name)
    {
        String ascii = Normalizer.normalize(StringUtils.defaultString(name), Normalizer.Form.NFD)
            .replaceAll("\\p{M}", "").toLowerCase(Locale.ROOT);
        String id = trimSeparators(ascii.replaceAll("[^a-z0-9]+", SEPARATOR));
        id = trimSeparators(StringUtils.left(id, MAX_LENGTH));
        return id.length() < MIN_LENGTH ? "" : id;
    }

    /**
     * Makes an identifier unique by appending {@code -2}, {@code -3}… while it is already taken.
     *
     * @param id a valid identifier, possibly empty
     * @param taken tells whether an identifier is already used
     * @return the identifier, or a variant of it which is not taken, or an empty string if {@code id} is empty
     */
    public static String makeUnique(String id, Predicate<String> taken)
    {
        if (id.isEmpty() || !taken.test(id)) {
            return id;
        }
        int number = 2;
        String candidate;
        do {
            String suffix = SEPARATOR + number++;
            candidate = trimSeparators(StringUtils.left(id, MAX_LENGTH - suffix.length())) + suffix;
        } while (taken.test(candidate));
        return candidate;
    }

    private static String trimSeparators(String value)
    {
        return StringUtils.strip(value, SEPARATOR);
    }
}
