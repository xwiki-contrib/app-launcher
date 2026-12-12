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
import org.xwiki.model.reference.DocumentReference;
import org.xwiki.stability.Unstable;

/**
 * Reads and writes the favorites of a user, i.e. the ordered list of shortcuts pinned by that user, stored on the
 * user profile.
 * <p>
 * Default shortcuts of the catalog are always part of the favorites: they are displayed even when they are missing
 * from the stored list, and added back when the list is saved.
 *
 * @version $Id$
 * @since 1.0.0
 */
@Role
@Unstable
public interface UserFavoritesManager
{
    /**
     * @param user a user, {@code null} for a guest
     * @return the references stored on the profile of the user, in their order, without the invalid ones; an empty
     *     list for a guest or a user without favorites
     */
    List<ShortcutReference> getStoredFavorites(DocumentReference user);

    /**
     * Computes the favorites to display: first the default shortcuts that are missing from the stored list, in
     * catalog order, then the shortcuts of the stored list, in their order. Duplicated, unknown and archived
     * shortcuts are ignored.
     *
     * @param user a user, {@code null} for a guest who only gets the default shortcuts
     * @return the shortcuts to display, in display order
     */
    List<Shortcut> getDisplayedFavorites(DocumentReference user);

    /**
     * Saves the favorites of a user. Duplicated and unknown references are removed; archived shortcuts are kept so
     * that they come back if they are restored, including the archived shortcuts already stored but missing from the
     * given references (they are not displayed, so the caller cannot send them back), which are added at the end;
     * missing default shortcuts are added first, in catalog order.
     *
     * @param user the user, who must be the current user
     * @param references the references to save, in display order
     * @return the favorites to display after the save, as computed by {@link #getDisplayedFavorites(DocumentReference)}
     * @throws AppLauncherException {@link AppLauncherException.Reason#FORBIDDEN} if the user is a guest or is not the
     *     current user, {@link AppLauncherException.Reason#NOT_FOUND} if the user profile doesn't exist,
     *     {@link AppLauncherException.Reason#ERROR} if the profile cannot be read or saved
     */
    List<Shortcut> setFavorites(DocumentReference user, List<ShortcutReference> references)
        throws AppLauncherException;
}
