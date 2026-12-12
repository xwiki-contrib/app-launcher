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

import org.apache.commons.lang3.StringUtils;

/**
 * Values of a shortcut entered by an administrator, before validation.
 *
 * @param id the identifier, only taken into account when creating the shortcut
 * @param name the displayed name
 * @param description the plain text description
 * @param categoryId the identifier of the category
 * @param url the address of the web application
 * @param byDefault whether the shortcut is always part of the user favorites
 * @param archived whether the shortcut is archived
 * @param recommended whether the shortcut is highlighted to users
 * @param labelId the identifier of the label put on the tile, empty for none
 * @version $Id$
 * @since 1.0.0
 */
public record ShortcutInput(String id, String name, String description, String categoryId, String url,
    boolean byDefault, boolean archived, boolean recommended, String labelId)
{
    /**
     * Creates the input, trimming text values and replacing {@code null} by empty strings.
     *
     * @param id the identifier, only taken into account when creating the shortcut
     * @param name the displayed name
     * @param description the plain text description
     * @param categoryId the identifier of the category
     * @param url the address of the web application
     * @param byDefault whether the shortcut is always part of the user favorites
     * @param archived whether the shortcut is archived
     * @param recommended whether the shortcut is highlighted to users
     * @param labelId the identifier of the label put on the tile, empty for none
     */
    public ShortcutInput
    {
        id = StringUtils.trimToEmpty(id);
        name = StringUtils.trimToEmpty(name);
        description = StringUtils.trimToEmpty(description);
        categoryId = StringUtils.trimToEmpty(categoryId);
        url = StringUtils.trimToEmpty(url);
        labelId = StringUtils.trimToEmpty(labelId);
    }

    /**
     * Creates an input for a shortcut that has no label.
     *
     * @param id the identifier, only taken into account when creating the shortcut
     * @param name the displayed name
     * @param description the plain text description
     * @param categoryId the identifier of the category
     * @param url the address of the web application
     * @param byDefault whether the shortcut is always part of the user favorites
     * @param archived whether the shortcut is archived
     * @param recommended whether the shortcut is highlighted to users
     */
    @SuppressWarnings("checkstyle:ParameterNumber")
    public ShortcutInput(String id, String name, String description, String categoryId, String url,
        boolean byDefault, boolean archived, boolean recommended)
    {
        this(id, name, description, categoryId, url, byDefault, archived, recommended, "");
    }

    /**
     * Creates an input for a shortcut that is not recommended.
     *
     * @param id the identifier, only taken into account when creating the shortcut
     * @param name the displayed name
     * @param description the plain text description
     * @param categoryId the identifier of the category
     * @param url the address of the web application
     * @param byDefault whether the shortcut is always part of the user favorites
     * @param archived whether the shortcut is archived
     */
    public ShortcutInput(String id, String name, String description, String categoryId, String url,
        boolean byDefault, boolean archived)
    {
        this(id, name, description, categoryId, url, byDefault, archived, false, "");
    }
}
