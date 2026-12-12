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

import java.net.URI;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;
import java.util.function.BiFunction;

import javax.inject.Inject;
import javax.inject.Provider;
import javax.inject.Singleton;

import org.apache.commons.lang3.StringUtils;
import org.slf4j.Logger;
import org.xwiki.component.annotation.Component;
import org.xwiki.contrib.applauncher.Category;
import org.xwiki.contrib.applauncher.Label;
import org.xwiki.contrib.applauncher.Shortcut;
import org.xwiki.model.reference.DocumentReference;
import org.xwiki.model.reference.LocalDocumentReference;
import org.xwiki.model.reference.WikiReference;
import org.xwiki.query.Query;
import org.xwiki.query.QueryException;
import org.xwiki.query.QueryManager;

import com.xpn.xwiki.XWikiContext;
import com.xpn.xwiki.XWikiException;
import com.xpn.xwiki.doc.XWikiDocument;
import com.xpn.xwiki.objects.BaseObject;

/**
 * Reads the catalog from the data pages ({@code AppLauncher.Data.Categories.<id>},
 * {@code AppLauncher.Data.Labels.<id>} and {@code AppLauncher.Data.Shortcuts.<id>}) and keeps one snapshot per wiki in
 * memory.
 * <p>
 * The data pages are read without checking the rights of the current user: they are closed to users only so that
 * they don't show up in the wiki. Entries with invalid data are skipped and logged.
 *
 * @version $Id$
 * @since 1.0.0
 */
@Component
@Singleton
public class DefaultCatalogStore implements CatalogStore
{
    private static final String DATA_QUERY =
        "select doc.name from Document doc, doc.object(%s) as obj where doc.space = :space order by doc.name";

    private static final String SPACE_PARAMETER = "space";

    @Inject
    private Provider<XWikiContext> contextProvider;

    @Inject
    private QueryManager queryManager;

    @Inject
    private IconUrlResolver iconUrlResolver;

    @Inject
    private Logger logger;

    private final Map<String, CatalogSnapshot> catalogs = new ConcurrentHashMap<>();

    /**
     * Incremented on each invalidation, so that a catalog read concurrently with a modification is not cached.
     */
    private final AtomicLong generation = new AtomicLong();

    @Override
    public CatalogSnapshot getCatalog(String wikiId)
    {
        CatalogSnapshot catalog = this.catalogs.get(wikiId);
        if (catalog == null) {
            long loadGeneration = this.generation.get();
            Optional<CatalogSnapshot> loaded = load(wikiId);
            catalog = loaded.orElse(CatalogSnapshot.EMPTY);
            if (loaded.isPresent() && loadGeneration == this.generation.get()) {
                this.catalogs.put(wikiId, catalog);
            }
        }
        return catalog;
    }

    @Override
    public void invalidate(String wikiId)
    {
        this.generation.incrementAndGet();
        this.catalogs.remove(wikiId);
    }

    private Optional<CatalogSnapshot> load(String wikiId)
    {
        try {
            List<Category> categories = readEntries(wikiId, AppLauncherModel.CATEGORIES_SPACE,
                AppLauncherModel.CATEGORY_CLASS, AppLauncherModel.CATEGORY_CLASS_NAME, this::readCategory);
            List<Label> labels = readEntries(wikiId, AppLauncherModel.LABELS_SPACE, AppLauncherModel.LABEL_CLASS,
                AppLauncherModel.LABEL_CLASS_NAME, this::readLabel);
            List<Shortcut> shortcuts = readEntries(wikiId, AppLauncherModel.SHORTCUTS_SPACE,
                AppLauncherModel.SHORTCUT_CLASS, AppLauncherModel.SHORTCUT_CLASS_NAME, this::readShortcut);
            return Optional.of(new CatalogSnapshot(categories, labels, shortcuts, readNewDuration(wikiId)));
        } catch (QueryException | XWikiException e) {
            this.logger.error("Failed to read the App Launcher catalog of wiki [{}].", wikiId, e);
            return Optional.empty();
        }
    }

    private int readNewDuration(String wikiId) throws XWikiException
    {
        XWikiContext xcontext = this.contextProvider.get();
        BaseObject settings = xcontext.getWiki()
            .getDocument(new DocumentReference(AppLauncherModel.SETTINGS_DOCUMENT, new WikiReference(wikiId)), xcontext)
            .getXObject(AppLauncherModel.SETTINGS_CLASS);
        int duration = settings != null ? settings.getIntValue(AppLauncherModel.SETTINGS_NEW_DURATION, -1) : -1;
        return duration >= 0 && duration <= AppLauncherModel.MAX_NEW_DURATION ? duration
            : AppLauncherModel.DEFAULT_NEW_DURATION;
    }

    private <T> List<T> readEntries(String wikiId, List<String> space, LocalDocumentReference classReference,
        String className, BiFunction<XWikiDocument, BaseObject, Optional<T>> reader)
        throws QueryException, XWikiException
    {
        List<String> names = this.queryManager.createQuery(String.format(DATA_QUERY, className), Query.XWQL)
            .setWiki(wikiId).bindValue(SPACE_PARAMETER, String.join(".", space)).execute();

        XWikiContext xcontext = this.contextProvider.get();
        List<T> entries = new ArrayList<>();
        for (String name : names) {
            XWikiDocument document = xcontext.getWiki().getDocument(new DocumentReference(wikiId, space, name),
                xcontext);
            BaseObject object = document.getXObject(classReference);
            if (object != null) {
                reader.apply(document, object).ifPresent(entries::add);
            }
        }
        return entries;
    }

    private Optional<Category> readCategory(XWikiDocument document, BaseObject object)
    {
        String id = document.getDocumentReference().getName();
        String label = StringUtils.trimToEmpty(object.getStringValue(AppLauncherModel.CATEGORY_LABEL));
        if (!AppLauncherModel.ID_PATTERN.matcher(id).matches() || label.isEmpty()) {
            this.logger.warn("Ignoring the App Launcher category [{}]: invalid identifier or missing label.",
                document.getDocumentReference());
            return Optional.empty();
        }
        return Optional.of(new Category(id, label, object.getIntValue(AppLauncherModel.CATEGORY_ORDER),
            object.getIntValue(AppLauncherModel.ARCHIVED) == 1));
    }

    private Optional<Label> readLabel(XWikiDocument document, BaseObject object)
    {
        String id = document.getDocumentReference().getName();
        String text = StringUtils.trimToEmpty(object.getStringValue(AppLauncherModel.LABEL_TEXT));
        if (!AppLauncherModel.ID_PATTERN.matcher(id).matches() || text.isEmpty()) {
            this.logger.warn("Ignoring the App Launcher label [{}]: invalid identifier or missing text.",
                document.getDocumentReference());
            return Optional.empty();
        }
        return Optional.of(new Label(id, text, object.getIntValue(AppLauncherModel.ARCHIVED) == 1));
    }

    private Optional<Shortcut> readShortcut(XWikiDocument document, BaseObject object)
    {
        DocumentReference reference = document.getDocumentReference();
        String id = reference.getName();
        String name = StringUtils.trimToEmpty(object.getStringValue(AppLauncherModel.SHORTCUT_NAME));
        String categoryId = StringUtils.trimToEmpty(object.getStringValue(AppLauncherModel.SHORTCUT_CATEGORY));
        Optional<URI> url = ShortcutUrls.parse(object.getStringValue(AppLauncherModel.SHORTCUT_URL));
        if (!AppLauncherModel.ID_PATTERN.matcher(id).matches() || name.isEmpty() || categoryId.isEmpty()
            || url.isEmpty()) {
            this.logger.warn("Ignoring the App Launcher shortcut [{}]: invalid identifier or URL, or missing name or "
                + "category.", reference);
            return Optional.empty();
        }
        Optional<String> iconUrl = this.iconUrlResolver.resolve(reference.getWikiReference().getName(),
            object.getStringValue(AppLauncherModel.SHORTCUT_ICON));
        return Optional.of(new Shortcut(id, name, object.getLargeStringValue(AppLauncherModel.SHORTCUT_DESCRIPTION),
            categoryId, url.get(), iconUrl, object.getIntValue(AppLauncherModel.SHORTCUT_BY_DEFAULT) == 1,
            object.getIntValue(AppLauncherModel.ARCHIVED) == 1,
            object.getIntValue(AppLauncherModel.SHORTCUT_RECOMMENDED) == 1,
            StringUtils.trimToEmpty(object.getStringValue(AppLauncherModel.SHORTCUT_LABEL)),
            Optional.ofNullable(object.getDateValue(AppLauncherModel.SHORTCUT_CREATION_DATE)).map(Date::toInstant)));
    }
}
