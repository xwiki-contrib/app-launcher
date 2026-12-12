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

import java.util.Locale;

import org.xwiki.stability.Unstable;

/**
 * The ways a list of shortcuts can be displayed by the App Launcher macros. Each mode is implemented by the
 * {@link ShortcutLayout} component whose hint is {@link #getHint()}.
 *
 * @version $Id$
 * @since 1.0.0
 */
@Unstable
public enum DisplayMode
{
    /**
     * Tiles with the logo above the name of each shortcut.
     */
    CARDS,

    /**
     * Horizontal cards with the logo then the name of each shortcut.
     */
    BAR,

    /**
     * Small logos only.
     */
    ICONS;

    /**
     * @return the hint of the {@link ShortcutLayout} component implementing this mode, i.e. the lowercase name
     */
    public String getHint()
    {
        return name().toLowerCase(Locale.ROOT);
    }
}
