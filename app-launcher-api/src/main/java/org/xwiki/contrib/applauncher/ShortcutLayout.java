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

import org.xwiki.component.annotation.Role;
import org.xwiki.rendering.block.Block;
import org.xwiki.stability.Unstable;

/**
 * Displays a list of shortcuts in a given mode. The component hint is the {@link DisplayMode#getHint() hint} of the
 * display mode, for example {@code cards}.
 * <p>
 * A layout only renders the list itself: the surrounding block (title, messages, style sheet) is produced by the
 * macro. Every value coming from the catalog must be put in the produced blocks as data (words, link references,
 * parameters), never as raw markup, so that the renderer escapes it.
 *
 * @version $Id$
 * @since 1.0.0
 */
@Role
@Unstable
public interface ShortcutLayout
{
    /**
     * @param context the shortcuts to display
     * @return the blocks displaying the shortcuts, empty if there is nothing to display
     */
    List<Block> render(LayoutContext context);
}
