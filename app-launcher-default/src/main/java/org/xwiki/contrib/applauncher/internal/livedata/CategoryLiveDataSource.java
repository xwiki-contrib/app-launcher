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
package org.xwiki.contrib.applauncher.internal.livedata;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import javax.inject.Named;

import org.xwiki.component.annotation.Component;
import org.xwiki.component.annotation.InstantiationStrategy;
import org.xwiki.component.descriptor.ComponentInstantiationStrategy;
import org.xwiki.contrib.applauncher.Category;
import org.xwiki.contrib.applauncher.internal.CatalogEntryType;
import org.xwiki.contrib.applauncher.internal.CatalogSnapshot;
import org.xwiki.livedata.LiveDataPropertyDescriptor;
import org.xwiki.livedata.LiveDataSource;

/**
 * Live Data source listing the categories of the catalog in the administration section.
 *
 * @version $Id$
 * @since 1.0.0
 */
@Component(roles = LiveDataSource.class)
@Named(CategoryLiveDataSource.SOURCE_ID)
@InstantiationStrategy(ComponentInstantiationStrategy.PER_LOOKUP)
public class CategoryLiveDataSource extends AbstractCatalogLiveDataSource
{
    /**
     * The identifier of the source.
     */
    public static final String SOURCE_ID = "app-launcher-categories";

    private static final String LABEL = "label";

    private static final String ORDER = "order";

    private static final String SHORTCUTS = "shortcuts";


    @Override
    protected List<Map<String, Object>> getEntries(CatalogSnapshot catalog)
    {
        List<Map<String, Object>> entries = new ArrayList<>();
        for (Category category : catalog.getCategories(true)) {
            Map<String, Object> entry = new LinkedHashMap<>();
            entry.put(ID, category.id());
            entry.put(LABEL, category.label());
            entry.put(EDIT_URL, getEditUrl(CatalogEntryType.CATEGORY, category.id()));
            entry.put(ORDER, category.order());
            entry.put(SHORTCUTS, catalog.countActiveShortcuts(category.id()));
            entry.put(ARCHIVED, category.archived());
            entry.put(ACTIONS,
                getActions(CatalogEntryType.CATEGORY, category.id(), category.label(), category.archived()));
            entries.add(entry);
        }
        return entries;
    }

    @Override
    public List<LiveDataPropertyDescriptor> getPropertyDescriptors()
    {
        return List.of(property(ID, STRING_TYPE, TEXT, TEXT), linkProperty(LABEL, EDIT_URL),
            property(ORDER, NUMBER_TYPE, TEXT, NUMBER), property(SHORTCUTS, NUMBER_TYPE, TEXT, NUMBER),
            property(ARCHIVED, BOOLEAN_TYPE, BOOLEAN, BOOLEAN), property(EDIT_URL, STRING_TYPE, TEXT, null),
            property(ACTIONS, STRING_TYPE, HTML, null));
    }

    @Override
    public List<String> getDefaultProperties()
    {
        return List.of(LABEL, ID, ORDER, SHORTCUTS, ARCHIVED, ACTIONS);
    }
}
