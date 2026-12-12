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
package org.xwiki.contrib.applauncher.internal.macro;

import java.util.List;

import org.xwiki.contrib.applauncher.DisplayMode;
import org.xwiki.contrib.applauncher.ShortcutList;
import org.xwiki.contrib.applauncher.ShortcutListSource;
import org.xwiki.properties.annotation.PropertyDescription;
import org.xwiki.properties.annotation.PropertyDisplayType;
import org.xwiki.properties.annotation.PropertyName;
import org.xwiki.properties.annotation.PropertyOrder;

/**
 * Parameters of the {@code app-launcher} macro.
 *
 * @version $Id$
 * @since 1.0.0
 */
public class AppLauncherMacroParameters
{
    private ShortcutListSource source = ShortcutListSource.FAVORITES;

    private List<String> apps;

    private DisplayMode display = DisplayMode.CARDS;

    private String title;

    private Integer limit;

    /**
     * @return which shortcuts are displayed
     */
    public ShortcutListSource getSource()
    {
        return this.source;
    }

    /**
     * @param source which shortcuts are displayed
     */
    @PropertyName("Source")
    @PropertyDescription("Which shortcuts are displayed.")
    @PropertyOrder(1)
    public void setSource(ShortcutListSource source)
    {
        this.source = source;
    }

    /**
     * @return the identifiers of the shortcuts of the selection, in display order, or {@code null} when not set
     */
    public List<String> getApps()
    {
        return this.apps;
    }

    /**
     * @param apps the identifiers of the shortcuts of the selection, in display order
     */
    @PropertyName("Shortcuts")
    @PropertyDescription("The shortcuts to display, in display order. Only used with the selection source.")
    @PropertyDisplayType(ShortcutList.class)
    @PropertyOrder(5)
    public void setApps(List<String> apps)
    {
        this.apps = apps;
    }

    /**
     * @return how the shortcuts are displayed
     */
    public DisplayMode getDisplay()
    {
        return this.display;
    }

    /**
     * @param display how the shortcuts are displayed
     */
    @PropertyName("Display")
    @PropertyDescription("How the shortcuts are displayed.")
    @PropertyOrder(2)
    public void setDisplay(DisplayMode display)
    {
        this.display = display;
    }

    /**
     * @return the title displayed above the shortcuts, or {@code null} when not set
     */
    public String getTitle()
    {
        return this.title;
    }

    /**
     * @param title the title displayed above the shortcuts
     */
    @PropertyName("Title")
    @PropertyDescription("The title displayed above the shortcuts.")
    @PropertyOrder(3)
    public void setTitle(String title)
    {
        this.title = title;
    }

    /**
     * @return the maximum number of favorites displayed, or {@code null} for no limit
     */
    public Integer getLimit()
    {
        return this.limit;
    }

    /**
     * @param limit the maximum number of favorites displayed, at least 1
     */
    @PropertyName("Limit")
    @PropertyDescription("The maximum number of favorites displayed. Only used with the favorites and personal "
        + "sources.")
    @PropertyOrder(4)
    public void setLimit(Integer limit)
    {
        this.limit = limit;
    }
}
