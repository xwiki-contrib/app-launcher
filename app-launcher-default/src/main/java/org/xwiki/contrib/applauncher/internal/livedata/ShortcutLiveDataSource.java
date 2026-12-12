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
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import javax.inject.Named;

import org.xwiki.component.annotation.Component;
import org.xwiki.component.annotation.InstantiationStrategy;
import org.xwiki.component.descriptor.ComponentInstantiationStrategy;
import org.xwiki.contrib.applauncher.Category;
import org.xwiki.contrib.applauncher.Shortcut;
import org.xwiki.contrib.applauncher.internal.CatalogEntryType;
import org.xwiki.contrib.applauncher.internal.CatalogSnapshot;
import org.xwiki.livedata.LiveDataPropertyDescriptor;
import org.xwiki.livedata.LiveDataSource;
import org.xwiki.xml.XMLUtils;

/**
 * Live Data source listing the shortcuts of the catalog in the administration section.
 *
 * @version $Id$
 * @since 1.0.0
 */
@Component(roles = LiveDataSource.class)
@Named(ShortcutLiveDataSource.SOURCE_ID)
@InstantiationStrategy(ComponentInstantiationStrategy.PER_LOOKUP)
public class ShortcutLiveDataSource extends AbstractCatalogLiveDataSource
{
    /**
     * The identifier of the source.
     */
    public static final String SOURCE_ID = "app-launcher-shortcuts";

    private static final String NAME = "name";

    private static final String LOGO = "logo";

    private static final String CATEGORY = "category";

    private static final String URL = "url";

    private static final String BY_DEFAULT = "byDefault";

    private static final String RECOMMENDED = "recommended";

    private static final String TAG = "tag";

    @Override
    protected List<Map<String, Object>> getEntries(CatalogSnapshot catalog)
    {
        Map<String, String> categoryLabels = new HashMap<>();
        catalog.getCategories(true).forEach(category -> categoryLabels.put(category.id(), category.label()));

        Map<String, String> labelTexts = new HashMap<>();
        catalog.getLabels(true).forEach(label -> labelTexts.put(label.id(), label.text()));

        List<Map<String, Object>> entries = new ArrayList<>();
        for (Shortcut shortcut : catalog.getShortcuts(true)) {
            Map<String, Object> entry = new LinkedHashMap<>();
            entry.put(ID, shortcut.id());
            entry.put(LOGO, shortcut.iconUrl()
                .map(url -> String.format("<img src=\"%s\" alt=\"\" class=\"app-launcher-admin-logo\"/>",
                    XMLUtils.escapeAttributeValue(url)))
                .orElse(""));
            entry.put(NAME, shortcut.name());
            entry.put(EDIT_URL, getEditUrl(CatalogEntryType.SHORTCUT, shortcut.id()));
            entry.put(CATEGORY, categoryLabels.getOrDefault(shortcut.categoryId(), shortcut.categoryId()));
            entry.put(URL, shortcut.url().toString());
            entry.put(BY_DEFAULT, shortcut.byDefault());
            entry.put(RECOMMENDED, shortcut.recommended());
            entry.put(TAG, labelTexts.getOrDefault(shortcut.labelId(), ""));
            entry.put(ARCHIVED, shortcut.archived());
            entry.put(ACTIONS,
                getActions(CatalogEntryType.SHORTCUT, shortcut.id(), shortcut.name(), shortcut.archived()));
            entries.add(entry);
        }
        return entries;
    }

    @Override
    public List<LiveDataPropertyDescriptor> getPropertyDescriptors()
    {
        LiveDataPropertyDescriptor category = property(CATEGORY, STRING_TYPE, TEXT, "list");
        List<Map<String, Object>> options = new ArrayList<>();
        for (Category value : getCategoryOptions()) {
            options.add(Map.of("value", value.label(), "label", value.label()));
        }
        category.getFilter().setParameter("options", options);

        return List.of(property(ID, STRING_TYPE, TEXT, TEXT), property(LOGO, STRING_TYPE, HTML, null),
            linkProperty(NAME, EDIT_URL), category, linkProperty(URL, URL),
            property(BY_DEFAULT, BOOLEAN_TYPE, BOOLEAN, BOOLEAN),
            property(RECOMMENDED, BOOLEAN_TYPE, BOOLEAN, BOOLEAN), property(TAG, STRING_TYPE, TEXT, TEXT),
            property(ARCHIVED, BOOLEAN_TYPE, BOOLEAN, BOOLEAN),
            property(EDIT_URL, STRING_TYPE, TEXT, null), property(ACTIONS, STRING_TYPE, HTML, null));
    }

    @Override
    public List<String> getDefaultProperties()
    {
        return List.of(NAME, CATEGORY, TAG, BY_DEFAULT, RECOMMENDED, ARCHIVED, ACTIONS);
    }
}
