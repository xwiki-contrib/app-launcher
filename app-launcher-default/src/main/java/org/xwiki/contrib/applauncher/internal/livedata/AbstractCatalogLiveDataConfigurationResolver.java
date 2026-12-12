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
import java.util.List;

import javax.inject.Inject;
import javax.inject.Named;
import javax.inject.Provider;

import org.xwiki.component.manager.ComponentLookupException;
import org.xwiki.component.manager.ComponentManager;
import org.xwiki.livedata.LiveDataConfiguration;
import org.xwiki.livedata.LiveDataConfigurationResolver;
import org.xwiki.livedata.LiveDataEntryDescriptor;
import org.xwiki.livedata.LiveDataException;
import org.xwiki.livedata.LiveDataMeta;
import org.xwiki.livedata.LiveDataQuery;
import org.xwiki.livedata.LiveDataSource;

/**
 * Completes the configuration of a Live Data using one of the catalog sources: property descriptors, entry
 * identifier, displayed properties and default filter hiding archived entries.
 * <p>
 * Live Data looks up this component by the identifier of the source. Values set explicitly in the configuration
 * (for example the properties of the macro) are kept.
 *
 * @version $Id$
 * @since 1.0.0
 */
public abstract class AbstractCatalogLiveDataConfigurationResolver
    implements LiveDataConfigurationResolver<LiveDataConfiguration>
{
    @Inject
    @Named("context")
    private Provider<ComponentManager> componentManagerProvider;

    @Override
    public LiveDataConfiguration resolve(LiveDataConfiguration input) throws LiveDataException
    {
        AbstractCatalogLiveDataSource source = getSource();
        input.setMeta(resolveMeta(input.getMeta() != null ? input.getMeta() : new LiveDataMeta(), source));
        input.setQuery(resolveQuery(input.getQuery() != null ? input.getQuery() : new LiveDataQuery(), source));
        return input;
    }

    private LiveDataMeta resolveMeta(LiveDataMeta meta, AbstractCatalogLiveDataSource source)
    {
        if (meta.getPropertyDescriptors() == null || meta.getPropertyDescriptors().isEmpty()) {
            meta.setPropertyDescriptors(source.getPropertyDescriptors());
        }
        if (meta.getEntryDescriptor() == null) {
            meta.setEntryDescriptor(new LiveDataEntryDescriptor());
        }
        if (meta.getEntryDescriptor().getIdProperty() == null) {
            meta.getEntryDescriptor().setIdProperty(AbstractCatalogLiveDataSource.ID);
        }
        return meta;
    }

    private LiveDataQuery resolveQuery(LiveDataQuery query, AbstractCatalogLiveDataSource source)
    {
        if (query.getProperties() == null || query.getProperties().isEmpty()) {
            query.setProperties(source.getDefaultProperties());
        }
        if (query.getFilters() == null || query.getFilters().isEmpty()) {
            // Archived entries are hidden by default; the administrator can remove the filter to see them.
            List<LiveDataQuery.Filter> filters = new ArrayList<>();
            filters.add(new LiveDataQuery.Filter(AbstractCatalogLiveDataSource.ARCHIVED, "equals", false));
            query.setFilters(filters);
        }
        return query;
    }

    /**
     * @return the identifier of the Live Data source, also the hint of this component
     */
    protected abstract String getSourceId();

    private AbstractCatalogLiveDataSource getSource() throws LiveDataException
    {
        try {
            return (AbstractCatalogLiveDataSource) this.componentManagerProvider.get()
                .getInstance(LiveDataSource.class, getSourceId());
        } catch (ComponentLookupException e) {
            throw new LiveDataException("Failed to get the Live Data source " + getSourceId(), e);
        }
    }
}
