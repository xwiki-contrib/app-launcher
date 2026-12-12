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
package org.xwiki.contrib.applauncher.script;

import java.util.List;

import javax.inject.Inject;
import javax.inject.Named;
import javax.inject.Singleton;

import org.xwiki.component.annotation.Component;
import org.xwiki.contrib.applauncher.Category;
import org.xwiki.contrib.applauncher.Label;
import org.xwiki.contrib.applauncher.Shortcut;
import org.xwiki.contrib.applauncher.ShortcutCatalog;
import org.xwiki.script.service.ScriptService;
import org.xwiki.stability.Unstable;

/**
 * Read access to the App Launcher catalog from scripts ({@code $services.appLauncher}), and entry point of the
 * administration service ({@code $services.appLauncher.administration}).
 *
 * @version $Id$
 * @since 1.0.0
 */
@Component
@Unstable
@Named("appLauncher")
@Singleton
public class AppLauncherScriptService implements ScriptService
{
    @Inject
    private ShortcutCatalog catalog;

    @Inject
    @Named(AdministrationScriptService.ROLE_HINT)
    private ScriptService administration;

    /**
     * @param includeArchived whether to include archived categories
     * @return the categories of the current wiki, sorted
     */
    public List<Category> getCategories(boolean includeArchived)
    {
        return this.catalog.getCategories(includeArchived);
    }

    /**
     * @param id the identifier of a category
     * @return the category, archived or not, or {@code null} if it doesn't exist
     */
    public Category getCategory(String id)
    {
        return this.catalog.getCategories(true).stream().filter(category -> category.id().equals(id)).findFirst()
            .orElse(null);
    }

    /**
     * @param includeArchived whether to include archived labels
     * @return the labels of the current wiki, sorted by text
     */
    public List<Label> getLabels(boolean includeArchived)
    {
        return this.catalog.getLabels(includeArchived);
    }

    /**
     * @param id the identifier of a label, may be empty
     * @return the label, archived or not, or {@code null} if it doesn't exist
     */
    public Label getLabel(String id)
    {
        return this.catalog.getLabel(id).orElse(null);
    }

    /**
     * @param includeArchived whether to include archived shortcuts
     * @return the shortcuts of the current wiki, in catalog order
     */
    public List<Shortcut> getShortcuts(boolean includeArchived)
    {
        return this.catalog.getShortcuts(includeArchived);
    }

    /**
     * @param id the identifier of a shortcut
     * @return the shortcut, archived or not, or {@code null} if it doesn't exist
     */
    public Shortcut getShortcut(String id)
    {
        return this.catalog.getShortcut(id).orElse(null);
    }

    /**
     * @param shortcut a shortcut of the catalog
     * @return whether the shortcut was created recently enough to be announced as new
     */
    public boolean isNew(Shortcut shortcut)
    {
        return this.catalog.isNew(shortcut);
    }

    /**
     * @return the service administrating the catalog
     */
    public AdministrationScriptService getAdministration()
    {
        return (AdministrationScriptService) this.administration;
    }
}
