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

import java.util.Optional;

import javax.inject.Inject;
import javax.inject.Named;
import javax.inject.Singleton;

import org.xwiki.component.annotation.Component;
import org.xwiki.contrib.applauncher.Shortcut;
import org.xwiki.contrib.applauncher.ShortcutCatalog;
import org.xwiki.contrib.applauncher.ShortcutSource;
import org.xwiki.model.reference.DocumentReference;

/**
 * Source of the shortcuts of the catalog of the current wiki, referenced as {@code app:<id>}.
 *
 * @version $Id$
 * @since 1.0.0
 */
@Component
@Named(AppShortcutSource.HINT)
@Singleton
public class AppShortcutSource implements ShortcutSource
{
    /**
     * The hint of this source, i.e. the source part of the references to catalog shortcuts.
     */
    public static final String HINT = "app";

    @Inject
    private ShortcutCatalog catalog;

    @Override
    public Optional<Shortcut> resolve(String id, DocumentReference user)
    {
        return this.catalog.getShortcut(id).filter(shortcut -> !shortcut.archived());
    }
}
