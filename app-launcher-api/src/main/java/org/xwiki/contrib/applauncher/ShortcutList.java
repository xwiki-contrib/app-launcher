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

import org.xwiki.stability.Unstable;

/**
 * Display type of a macro parameter holding an ordered list of shortcut identifiers.
 * <p>
 * This class is never instantiated: it is only used with
 * {@code @PropertyDisplayType(ShortcutList.class)} so that the WYSIWYG macro editor displays the parameter with the
 * {@code html_displayer/shortcutlist/edit.vm} template, i.e. the shortcut picker. The parameter itself keeps a
 * standard type, such as {@code List<String>}.
 *
 * @version $Id$
 * @since 1.0.0
 */
@Unstable
public final class ShortcutList
{
    private ShortcutList()
    {
        // Display type marker, not meant to be instantiated.
    }
}
