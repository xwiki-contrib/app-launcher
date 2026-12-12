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
 * Values of a category entered by an administrator, before validation.
 *
 * @param id the identifier, only taken into account when creating the category
 * @param label the displayed label
 * @param order the display order
 * @param archived whether the category is archived
 * @version $Id$
 * @since 1.0.0
 */
public record CategoryInput(String id, String label, int order, boolean archived)
{
    /**
     * Creates the input, trimming text values and replacing {@code null} by empty strings.
     *
     * @param id the identifier, only taken into account when creating the category
     * @param label the displayed label
     * @param order the display order
     * @param archived whether the category is archived
     */
    public CategoryInput
    {
        id = StringUtils.trimToEmpty(id);
        label = StringUtils.trimToEmpty(label);
    }
}
