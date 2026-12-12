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
package org.xwiki.contrib.applauncher.internal;

import org.xwiki.component.annotation.Role;

/**
 * Loads the catalog of a wiki from its data pages and keeps it in memory until it is invalidated.
 *
 * @version $Id$
 * @since 1.0.0
 */
@Role
public interface CatalogStore
{
    /**
     * @param wikiId the identifier of a wiki
     * @return the catalog of this wiki, read without checking the rights of the current user
     */
    CatalogSnapshot getCatalog(String wikiId);

    /**
     * Forgets the catalog of a wiki, so that it is read again on next access.
     *
     * @param wikiId the identifier of a wiki
     */
    void invalidate(String wikiId);
}
