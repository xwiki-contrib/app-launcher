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
 * A short text, such as "Beta" or "Maintenance", that an administrator can put on the tile of a shortcut. Labels are
 * managed in the catalog and have no effect on the favorites of the users.
 *
 * @param id the identifier of the label, unique and immutable
 * @param text the displayed text
 * @param archived whether the label is archived, hence no longer proposed for new shortcuts
 * @version $Id$
 * @since 1.0.0
 */
@Unstable
public record Label(String id, String text, boolean archived)
{
    /**
     * Creates a label.
     *
     * @param id the identifier of the label, unique and immutable
     * @param text the displayed text
     * @param archived whether the label is archived, hence no longer proposed for new shortcuts
     * @throws NullPointerException if {@code id} or {@code text} is {@code null}
     */
    public Label
    {
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(text, "text");
    }
}
