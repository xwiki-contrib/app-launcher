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

import java.util.Objects;

import org.xwiki.stability.Unstable;

/**
 * A category grouping shortcuts in the catalog.
 *
 * @param id the identifier of the category, unique and immutable
 * @param label the displayed label
 * @param order the position of the category, categories being sorted by ascending order
 * @param archived whether the category is archived
 * @version $Id$
 * @since 1.0.0
 */
@Unstable
public record Category(String id, String label, int order, boolean archived)
{
    /**
     * Creates a category.
     *
     * @param id the identifier of the category, unique and immutable
     * @param label the displayed label
     * @param order the position of the category, categories being sorted by ascending order
     * @param archived whether the category is archived
     * @throws NullPointerException if {@code id} or {@code label} is {@code null}
     */
    public Category
    {
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(label, "label");
    }
}
