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

import java.util.List;

import org.xwiki.stability.Unstable;

/**
 * What a {@link ShortcutLayout} has to display.
 *
 * @param shortcuts the shortcuts to display, in display order, already resolved: none of them is archived
 * @version $Id$
 * @since 1.0.0
 */
@Unstable
public record LayoutContext(List<Shortcut> shortcuts)
{
    /**
     * Creates a layout context.
     *
     * @param shortcuts the shortcuts to display, in display order; the list is copied
     * @throws NullPointerException if {@code shortcuts} is or contains {@code null}
     */
    public LayoutContext
    {
        shortcuts = List.copyOf(shortcuts);
    }
}
