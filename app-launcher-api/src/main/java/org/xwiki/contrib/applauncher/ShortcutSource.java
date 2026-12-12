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

import java.util.Optional;

import org.xwiki.component.annotation.Role;
import org.xwiki.model.reference.DocumentReference;
import org.xwiki.stability.Unstable;

/**
 * A source of shortcuts, designated by the {@link ShortcutReference#source() source} part of a shortcut reference.
 * The component hint is that source, for example {@code app} for the catalog.
 *
 * @version $Id$
 * @since 1.0.0
 */
@Role
@Unstable
public interface ShortcutSource
{
    /**
     * @param id the identifier of the shortcut within this source
     * @param user the user who will see the shortcut, {@code null} for a guest
     * @return the shortcut if it exists and can be displayed (i.e. is not archived), an empty optional otherwise
     */
    Optional<Shortcut> resolve(String id, DocumentReference user);
}
