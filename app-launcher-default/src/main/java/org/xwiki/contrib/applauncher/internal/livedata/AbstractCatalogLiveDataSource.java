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

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import javax.inject.Inject;
import javax.inject.Provider;

import org.xwiki.contrib.applauncher.Category;
import org.xwiki.contrib.applauncher.internal.CatalogEntryType;
import org.xwiki.contrib.applauncher.internal.CatalogSnapshot;
import org.xwiki.contrib.applauncher.internal.CatalogStore;
import org.xwiki.livedata.LiveData;
import org.xwiki.livedata.LiveDataEntryStore;
import org.xwiki.livedata.LiveDataException;
import org.xwiki.livedata.LiveDataPropertyDescriptor;
import org.xwiki.livedata.LiveDataPropertyDescriptorStore;
import org.xwiki.livedata.LiveDataQuery;
import org.xwiki.livedata.LiveDataSource;
import org.xwiki.livedata.WithParameters;
import org.xwiki.localization.ContextualLocalizationManager;
import org.xwiki.model.reference.DocumentReference;
import org.xwiki.model.reference.WikiReference;
import org.xwiki.security.authorization.ContextualAuthorizationManager;
import org.xwiki.security.authorization.Right;
import org.xwiki.xml.XMLUtils;

import com.xpn.xwiki.XWikiContext;

/**
 * Base class of the Live Data sources listing the catalog in the administration section. The entries are computed
 * from the catalog in memory, so that hidden data pages are listed whatever the preferences of the administrator.
 * <p>
 * Only the administrators of the current wiki can read the entries.
 *
 * @version $Id$
 * @since 1.0.0
 */
public abstract class AbstractCatalogLiveDataSource extends WithParameters
    implements LiveDataSource, LiveDataEntryStore, LiveDataPropertyDescriptorStore
{
    /**
     * The property holding the identifier of an entry.
     */
    public static final String ID = "id";

    /**
     * The property holding whether an entry is archived.
     */
    public static final String ARCHIVED = "archived";

    /**
     * The property holding the URL of the form editing an entry.
     */
    public static final String EDIT_URL = "editUrl";

    /**
     * The property holding the buttons acting on an entry.
     */
    public static final String ACTIONS = "actions";

    /**
     * The section of the wiki administration holding the catalog.
     */
    public static final String ADMINISTRATION_SECTION = "AppLauncher";

    /**
     * Type of a text property.
     */
    protected static final String STRING_TYPE = "String";

    /**
     * Type of a number property.
     */
    protected static final String NUMBER_TYPE = "Number";

    /**
     * Type of a boolean property.
     */
    protected static final String BOOLEAN_TYPE = "Boolean";

    /**
     * Displayer and filter of a text property.
     */
    protected static final String TEXT = "text";

    /**
     * Displayer and filter of a boolean property.
     */
    protected static final String BOOLEAN = "boolean";

    /**
     * Filter of a number property.
     */
    protected static final String NUMBER = "number";

    /**
     * Displayer of a property holding escaped HTML.
     */
    protected static final String HTML = "html";

    private static final String TRANSLATION_PREFIX = "applauncher.administration.";

    private static final String LINK = "link";

    private static final String PROPERTY_HREF = "propertyHref";

    @Inject
    protected Provider<XWikiContext> contextProvider;

    @Inject
    protected ContextualLocalizationManager localization;

    @Inject
    private CatalogStore store;

    @Inject
    private ContextualAuthorizationManager authorization;

    @Override
    public LiveDataEntryStore getEntries()
    {
        return this;
    }

    @Override
    public LiveDataPropertyDescriptorStore getProperties()
    {
        return this;
    }

    @Override
    public Optional<Map<String, Object>> get(Object entryId) throws LiveDataException
    {
        return getEntries(getCatalog()).stream().filter(entry -> entry.get(ID).equals(entryId)).findFirst();
    }

    @Override
    public LiveData get(LiveDataQuery query) throws LiveDataException
    {
        return LiveDataQueries.apply(getEntries(getCatalog()), query);
    }

    @Override
    public Collection<LiveDataPropertyDescriptor> get() throws LiveDataException
    {
        return getPropertyDescriptors();
    }

    /**
     * @param catalog the catalog of the current wiki
     * @return the entries, in catalog order
     */
    protected abstract List<Map<String, Object>> getEntries(CatalogSnapshot catalog);

    /**
     * @return the descriptors of the properties of the entries
     */
    public abstract List<LiveDataPropertyDescriptor> getPropertyDescriptors();

    /**
     * @return the properties displayed by default, in order
     */
    public abstract List<String> getDefaultProperties();

    /**
     * @param id the identifier of a property
     * @param type the type of the property ({@code String}, {@code Boolean}, {@code Number})
     * @param displayer the displayer of the property
     * @param filter the filter of the property, {@code null} if the property cannot be filtered
     * @return the descriptor of the property, sortable if it can be filtered
     */
    protected LiveDataPropertyDescriptor property(String id, String type, String displayer, String filter)
    {
        LiveDataPropertyDescriptor descriptor = new LiveDataPropertyDescriptor();
        descriptor.setId(id);
        descriptor.setName(translate("property." + id));
        descriptor.setType(type);
        descriptor.setVisible(!EDIT_URL.equals(id));
        descriptor.setDisplayer(new LiveDataPropertyDescriptor.DisplayerDescriptor(displayer));
        descriptor.setFilterable(filter != null);
        descriptor.setSortable(filter != null);
        if (filter != null) {
            descriptor.setFilter(new LiveDataPropertyDescriptor.FilterDescriptor(filter));
        }
        return descriptor;
    }

    /**
     * @param id the identifier of a text property
     * @param hrefProperty the property holding the target of the link
     * @return the descriptor of the property, displayed as a link, sortable and filtered as text
     */
    protected LiveDataPropertyDescriptor linkProperty(String id, String hrefProperty)
    {
        LiveDataPropertyDescriptor descriptor = property(id, STRING_TYPE, LINK, TEXT);
        descriptor.getDisplayer().setParameter(PROPERTY_HREF, hrefProperty);
        return descriptor;
    }

    /**
     * @param type the type of the entry
     * @param id the identifier of the entry
     * @return the URL of the form editing the entry in the administration section
     */
    protected String getEditUrl(CatalogEntryType type, String id)
    {
        XWikiContext xcontext = this.contextProvider.get();
        DocumentReference preferences = new DocumentReference(xcontext.getWikiId(), "XWiki", "XWikiPreferences");
        String queryString = String.format("editor=globaladmin&section=%s&appLauncherForm=%s&appLauncherId=%s",
            ADMINISTRATION_SECTION, type.getName(), URLEncoder.encode(id, StandardCharsets.UTF_8));
        return xcontext.getWiki().getURL(preferences, "admin", queryString, null, xcontext);
    }

    /**
     * @param type the type of the entry
     * @param id the identifier of the entry
     * @param name the displayed name of the entry, used in the confirmation messages
     * @param archived whether the entry is archived
     * @return the HTML of the buttons acting on the entry, every value being escaped
     */
    protected String getActions(CatalogEntryType type, String id, String name, boolean archived)
    {
        return button(type, id, name, archived ? "restore" : "archive")
            + button(type, id, name, "delete");
    }

    /**
     * @param key the end of a translation key, after {@code applauncher.administration.}
     * @param parameters the parameters of the message
     * @return the translated message, or the key if there is no translation
     */
    protected String translate(String key, Object... parameters)
    {
        String message = this.localization.getTranslationPlain(TRANSLATION_PREFIX + key, parameters);
        return message != null ? message : TRANSLATION_PREFIX + key;
    }

    private String button(CatalogEntryType type, String id, String name, String action)
    {
        return String.format("<button type=\"button\" class=\"btn btn-default btn-xs app-launcher-admin-action\" "
            + "data-app-launcher-action=\"%s\" data-app-launcher-type=\"%s\" data-app-launcher-id=\"%s\" "
            + "data-app-launcher-name=\"%s\">%s</button> ", action, type.getName(), XMLUtils.escapeAttributeValue(id),
            XMLUtils.escapeAttributeValue(name), XMLUtils.escape(translate("action." + action)));
    }

    /**
     * @return the categories of the current wiki, archived or not, to be proposed in filters; they are not
     *     confidential, so the rights of the current user are not checked
     */
    protected List<Category> getCategoryOptions()
    {
        return this.store.getCatalog(this.contextProvider.get().getWikiId()).getCategories(true);
    }

    private CatalogSnapshot getCatalog() throws LiveDataException
    {
        WikiReference wiki = new WikiReference(this.contextProvider.get().getWikiId());
        if (!this.authorization.hasAccess(Right.ADMIN, wiki)) {
            throw new LiveDataException("Only the administrators can list the App Launcher catalog.");
        }
        return this.store.getCatalog(wiki.getName());
    }
}
