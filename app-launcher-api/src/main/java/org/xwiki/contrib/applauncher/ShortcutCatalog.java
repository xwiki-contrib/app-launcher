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
import java.util.Optional;

import org.xwiki.component.annotation.Role;
import org.xwiki.stability.Unstable;

/**
 * Read access to the catalog of shortcuts, categories and labels of the current wiki.
 * <p>
 * The catalog is not confidential: it is returned whatever the rights of the current user.
 * <p>
 * Categories are sorted by order, then label, then identifier. Shortcuts are in catalog order: by order of their
 * category, then name, then identifier.
 *
 * @version $Id$
 * @since 1.0.0
 */
@Role
@Unstable
public interface ShortcutCatalog
{
    /**
     * @param includeArchived whether to include archived categories
     * @return the categories, sorted
     */
    List<Category> getCategories(boolean includeArchived);

    /**
     * @param includeArchived whether to include archived labels
     * @return the labels, sorted by text, then identifier
     */
    List<Label> getLabels(boolean includeArchived);

    /**
     * @param id the identifier of a label
     * @return the label, archived or not, or an empty optional if it doesn't exist
     */
    Optional<Label> getLabel(String id);

    /**
     * @param includeArchived whether to include archived shortcuts
     * @return the shortcuts, in catalog order
     */
    List<Shortcut> getShortcuts(boolean includeArchived);

    /**
     * @param id the identifier of a shortcut
     * @return the shortcut, archived or not, or an empty optional if it doesn't exist
     */
    Optional<Shortcut> getShortcut(String id);

    /**
     * @return the shortcuts that are not archived and always part of the user favorites, in catalog order
     */
    List<Shortcut> getDefaultShortcuts();

    /**
     * A shortcut is new during a limited time after its creation, set by the administrators of the wiki.
     *
     * @param shortcut a shortcut of the catalog
     * @return whether the shortcut was created recently enough to be announced as new
     */
    boolean isNew(Shortcut shortcut);
}
