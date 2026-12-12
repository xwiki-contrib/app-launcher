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

import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.Optional;

import org.xwiki.model.reference.LocalDocumentReference;

/**
 * The kinds of entries of the catalog, each stored as one page per entry in its own space.
 *
 * @version $Id$
 * @since 1.0.0
 */
public enum CatalogEntryType
{
    /**
     * A shortcut to a web application.
     */
    SHORTCUT(AppLauncherModel.SHORTCUTS_SPACE, AppLauncherModel.SHORTCUT_CLASS),

    /**
     * A category of shortcuts.
     */
    CATEGORY(AppLauncherModel.CATEGORIES_SPACE, AppLauncherModel.CATEGORY_CLASS),

    /**
     * A label that can be put on the tile of shortcuts.
     */
    LABEL(AppLauncherModel.LABELS_SPACE, AppLauncherModel.LABEL_CLASS);

    private final List<String> space;

    private final LocalDocumentReference classReference;

    CatalogEntryType(List<String> space, LocalDocumentReference classReference)
    {
        this.space = space;
        this.classReference = classReference;
    }

    /**
     * @return the space holding the pages of this kind of entry
     */
    public List<String> getSpace()
    {
        return this.space;
    }

    /**
     * @return the XWiki class of the object describing this kind of entry
     */
    public LocalDocumentReference getClassReference()
    {
        return this.classReference;
    }

    /**
     * @return the name of this type, as used in requests ({@code shortcut}, {@code category} or {@code label})
     */
    public String getName()
    {
        return name().toLowerCase(Locale.ROOT);
    }

    /**
     * @param name the name of a type, as used in requests
     * @return the matching type, or an empty optional if the name is unknown
     */
    public static Optional<CatalogEntryType> fromName(String name)
    {
        return Arrays.stream(values()).filter(type -> type.getName().equals(name)).findFirst();
    }
}
