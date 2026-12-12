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
import org.xwiki.contrib.applauncher.Label;
import org.xwiki.contrib.applauncher.internal.CatalogEntryType;
import org.xwiki.contrib.applauncher.internal.CatalogSnapshot;
import org.xwiki.livedata.LiveDataPropertyDescriptor;
import org.xwiki.livedata.LiveDataSource;

/**
 * Live Data source listing the labels of the catalog in the administration section.
 *
 * @version $Id$
 * @since 1.0.0
 */
@Component(roles = LiveDataSource.class)
@Named(LabelLiveDataSource.SOURCE_ID)
@InstantiationStrategy(ComponentInstantiationStrategy.PER_LOOKUP)
public class LabelLiveDataSource extends AbstractCatalogLiveDataSource
{
    /**
     * The identifier of the source.
     */
    public static final String SOURCE_ID = "app-launcher-labels";

    private static final String TEXT_PROPERTY = "text";

    private static final String SHORTCUTS = "shortcuts";

    @Override
    protected List<Map<String, Object>> getEntries(CatalogSnapshot catalog)
    {
        List<Map<String, Object>> entries = new ArrayList<>();
        for (Label label : catalog.getLabels(true)) {
            Map<String, Object> entry = new LinkedHashMap<>();
            entry.put(ID, label.id());
            entry.put(TEXT_PROPERTY, label.text());
            entry.put(EDIT_URL, getEditUrl(CatalogEntryType.LABEL, label.id()));
            entry.put(SHORTCUTS, catalog.countActiveShortcutsWithLabel(label.id()));
            entry.put(ARCHIVED, label.archived());
            entry.put(ACTIONS, getActions(CatalogEntryType.LABEL, label.id(), label.text(), label.archived()));
            entries.add(entry);
        }
        return entries;
    }

    @Override
    public List<LiveDataPropertyDescriptor> getPropertyDescriptors()
    {
        return List.of(property(ID, STRING_TYPE, TEXT, TEXT), linkProperty(TEXT_PROPERTY, EDIT_URL),
            property(SHORTCUTS, NUMBER_TYPE, TEXT, NUMBER), property(ARCHIVED, BOOLEAN_TYPE, BOOLEAN, BOOLEAN),
            property(EDIT_URL, STRING_TYPE, TEXT, null), property(ACTIONS, STRING_TYPE, HTML, null));
    }

    @Override
    public List<String> getDefaultProperties()
    {
        return List.of(TEXT_PROPERTY, ID, SHORTCUTS, ARCHIVED, ACTIONS);
    }
}
