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
 * Which shortcuts the {@code app-launcher} macro displays.
 *
 * @version $Id$
 * @since 1.0.0
 */
@Unstable
public enum ShortcutListSource
{
    /**
     * The default shortcuts and the favorites of the user viewing the page.
     */
    FAVORITES,

    /**
     * The favorites of the user viewing the page, without the default shortcuts.
     */
    PERSONAL,

    /**
     * The default shortcuts.
     */
    DEFAULT,

    /**
     * The shortcuts chosen for the page.
     */
    SELECTION;

    /**
     * @return the name used in the HTML produced by the macro, for example {@code favorites}
     */
    public String getHint()
    {
        return name().toLowerCase(Locale.ROOT);
    }
}
