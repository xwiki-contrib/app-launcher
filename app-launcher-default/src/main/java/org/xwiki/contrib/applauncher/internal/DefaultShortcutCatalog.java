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

import java.time.Instant;
import java.util.List;
import java.util.Optional;

import javax.inject.Inject;
import javax.inject.Provider;
import javax.inject.Singleton;

import org.xwiki.component.annotation.Component;
import org.xwiki.contrib.applauncher.Category;
import org.xwiki.contrib.applauncher.Label;
import org.xwiki.contrib.applauncher.Shortcut;
import org.xwiki.contrib.applauncher.ShortcutCatalog;

import com.xpn.xwiki.XWikiContext;

/**
 * Catalog of the current wiki, backed by the {@link CatalogStore}.
 *
 * @version $Id$
 * @since 1.0.0
 */
@Component
@Singleton
public class DefaultShortcutCatalog implements ShortcutCatalog
{
    @Inject
    private CatalogStore store;

    @Inject
    private Provider<XWikiContext> contextProvider;

    @Override
    public List<Category> getCategories(boolean includeArchived)
    {
        return getCatalog().getCategories(includeArchived);
    }

    @Override
    public List<Label> getLabels(boolean includeArchived)
    {
        return getCatalog().getLabels(includeArchived);
    }

    @Override
    public Optional<Label> getLabel(String id)
    {
        return getCatalog().getLabel(id);
    }

    @Override
    public List<Shortcut> getShortcuts(boolean includeArchived)
    {
        return getCatalog().getShortcuts(includeArchived);
    }

    @Override
    public Optional<Shortcut> getShortcut(String id)
    {
        return getCatalog().getShortcut(id);
    }

    @Override
    public List<Shortcut> getDefaultShortcuts()
    {
        return getCatalog().getDefaultShortcuts();
    }

    @Override
    public boolean isNew(Shortcut shortcut)
    {
        return getCatalog().isNew(shortcut, Instant.now());
    }

    private CatalogSnapshot getCatalog()
    {
        return this.store.getCatalog(this.contextProvider.get().getWikiId());
    }
}
