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

import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.xwiki.component.manager.ComponentManager;
import org.xwiki.livedata.LiveDataConfiguration;
import org.xwiki.livedata.LiveDataEntryDescriptor;
import org.xwiki.livedata.LiveDataException;
import org.xwiki.livedata.LiveDataMeta;
import org.xwiki.livedata.LiveDataPropertyDescriptor;
import org.xwiki.livedata.LiveDataQuery;
import org.xwiki.livedata.LiveDataSource;
import org.xwiki.test.junit5.mockito.ComponentTest;
import org.xwiki.test.junit5.mockito.InjectComponentManager;
import org.xwiki.test.junit5.mockito.InjectMockComponents;
import org.xwiki.test.mockito.MockitoComponentManager;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/**
 * Unit tests for {@link ShortcutLiveDataConfigurationResolver}, {@link CategoryLiveDataConfigurationResolver} and
 * {@link LabelLiveDataConfigurationResolver}.
 *
 * @version $Id$
 */
@ComponentTest
class CatalogLiveDataConfigurationResolverTest
{
    @InjectComponentManager
    private MockitoComponentManager componentManager;

    @InjectMockComponents
    private ShortcutLiveDataConfigurationResolver shortcutResolver;

    @InjectMockComponents
    private CategoryLiveDataConfigurationResolver categoryResolver;

    @InjectMockComponents
    private LabelLiveDataConfigurationResolver labelResolver;

    private final LiveDataPropertyDescriptor idDescriptor = new LiveDataPropertyDescriptor();

    @BeforeEach
    void setUp() throws Exception
    {
        this.componentManager.registerComponent(ComponentManager.class, "context", this.componentManager);
        ShortcutLiveDataSource source = mock(ShortcutLiveDataSource.class);
        when(source.getPropertyDescriptors()).thenReturn(List.of(this.idDescriptor));
        when(source.getDefaultProperties()).thenReturn(List.of("name", "id"));
        this.componentManager.registerComponent(LiveDataSource.class, ShortcutLiveDataSource.SOURCE_ID, source);
    }

    @Test
    void completesEmptyConfiguration() throws Exception
    {
        LiveDataConfiguration configuration = this.shortcutResolver.resolve(new LiveDataConfiguration());

        assertEquals(List.of(this.idDescriptor), List.copyOf(configuration.getMeta().getPropertyDescriptors()));
        assertEquals("id", configuration.getMeta().getEntryDescriptor().getIdProperty());
        assertEquals(List.of("name", "id"), configuration.getQuery().getProperties());
        assertEquals(List.of(new LiveDataQuery.Filter("archived", "equals", false)),
            configuration.getQuery().getFilters());
    }

    @Test
    void keepsExplicitValues() throws Exception
    {
        LiveDataConfiguration input = new LiveDataConfiguration();
        LiveDataMeta meta = new LiveDataMeta();
        LiveDataPropertyDescriptor descriptor = new LiveDataPropertyDescriptor();
        meta.setPropertyDescriptors(List.of(descriptor));
        LiveDataEntryDescriptor entryDescriptor = new LiveDataEntryDescriptor();
        entryDescriptor.setIdProperty("name");
        meta.setEntryDescriptor(entryDescriptor);
        input.setMeta(meta);
        LiveDataQuery query = new LiveDataQuery();
        query.setProperties(List.of("url"));
        query.setFilters(List.of(new LiveDataQuery.Filter("name", "contains", "ci")));
        input.setQuery(query);

        LiveDataConfiguration configuration = this.shortcutResolver.resolve(input);

        assertSame(input, configuration);
        assertEquals(List.of(descriptor), List.copyOf(configuration.getMeta().getPropertyDescriptors()));
        assertEquals("name", configuration.getMeta().getEntryDescriptor().getIdProperty());
        assertEquals(List.of("url"), configuration.getQuery().getProperties());
        assertEquals(List.of(new LiveDataQuery.Filter("name", "contains", "ci")),
            configuration.getQuery().getFilters());
    }

    @Test
    void missingSource()
    {
        assertThrows(LiveDataException.class, () -> this.categoryResolver.resolve(new LiveDataConfiguration()));
        assertThrows(LiveDataException.class, () -> this.labelResolver.resolve(new LiveDataConfiguration()));
    }
}
