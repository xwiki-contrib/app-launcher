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

import java.util.regex.Pattern;

import org.xwiki.stability.Unstable;

/**
 * Typed reference to a shortcut, made of a source and an identifier within that source. The serialized form is
 * {@code <source>:<id>}, for example {@code app:ci} for a shortcut of the catalog.
 * <p>
 * Both parts are made of lowercase ASCII letters, digits and hyphens, from 1 to 50 characters. This class only checks
 * the syntax: whether the referenced shortcut exists is decided by the source.
 *
 * @param source the source of the shortcut, for example {@code app} for the catalog
 * @param id the identifier of the shortcut within its source
 * @version $Id$
 * @since 1.0.0
 */
@Unstable
public record ShortcutReference(String source, String id)
{
    /**
     * The separator between the source and the identifier in the serialized form.
     */
    public static final String SEPARATOR = ":";

    private static final Pattern PART_PATTERN = Pattern.compile("[a-z0-9-]{1,50}");

    /**
     * Creates a reference after checking the syntax of both parts.
     *
     * @param source the source of the shortcut
     * @param id the identifier of the shortcut within its source
     * @throws IllegalArgumentException if a part is {@code null} or doesn't match {@code [a-z0-9-]{1,50}}
     */
    public ShortcutReference
    {
        checkPart(source, "source");
        checkPart(id, "identifier");
    }

    /**
     * Parses a serialized reference.
     *
     * @param value the serialized reference, for example {@code app:ci}
     * @return the parsed reference
     * @throws IllegalArgumentException if the value is {@code null}, has no source prefix or has an invalid part
     */
    public static ShortcutReference parse(String value)
    {
        if (value == null) {
            throw new IllegalArgumentException("The shortcut reference must not be null.");
        }
        int separatorIndex = value.indexOf(SEPARATOR);
        if (separatorIndex < 0) {
            throw new IllegalArgumentException(
                String.format("The shortcut reference [%s] has no source prefix.", value));
        }
        return new ShortcutReference(value.substring(0, separatorIndex), value.substring(separatorIndex + 1));
    }

    /**
     * @return the serialized form of this reference, accepted by {@link #parse(String)}
     */
    public String serialize()
    {
        return this.source + SEPARATOR + this.id;
    }

    @Override
    public String toString()
    {
        return serialize();
    }

    private static void checkPart(String value, String partName)
    {
        if (value == null || !PART_PATTERN.matcher(value).matches()) {
            throw new IllegalArgumentException(String.format(
                "Invalid shortcut reference %s [%s]: expected 1 to 50 characters among [a-z0-9-].", partName, value));
        }
    }
}
