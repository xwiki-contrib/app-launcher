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

import java.util.ArrayList;
import java.util.Collection;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

import javax.inject.Inject;
import javax.inject.Named;
import javax.inject.Provider;
import javax.inject.Singleton;

import org.apache.commons.lang3.StringUtils;
import org.apache.commons.lang3.exception.ExceptionUtils;
import org.slf4j.Logger;
import org.xwiki.component.annotation.Component;
import org.xwiki.contrib.applauncher.AppLauncherException;
import org.xwiki.contrib.applauncher.AppLauncherException.Reason;
import org.xwiki.contrib.applauncher.Shortcut;
import org.xwiki.contrib.applauncher.ShortcutCatalog;
import org.xwiki.contrib.applauncher.ShortcutReference;
import org.xwiki.contrib.applauncher.ShortcutResolver;
import org.xwiki.contrib.applauncher.UserFavoritesManager;
import org.xwiki.model.document.DocumentAuthors;
import org.xwiki.model.reference.DocumentReference;
import org.xwiki.user.UserReference;
import org.xwiki.user.UserReferenceResolver;

import com.xpn.xwiki.XWikiContext;
import com.xpn.xwiki.XWikiException;
import com.xpn.xwiki.doc.XWikiDocument;
import com.xpn.xwiki.objects.BaseObject;

/**
 * Stores the favorites of a user in a {@code AppLauncher.Code.UserFavoritesClass} object of the user profile, as
 * references separated by commas. The shortcuts are resolved against the catalog of the current wiki.
 *
 * @version $Id$
 * @since 1.0.0
 */
@Component
@Singleton
public class DefaultUserFavoritesManager implements UserFavoritesManager
{
    private static final String SEPARATOR = ",";

    private static final String SAVE_COMMENT = "AppLauncher: favorites updated";

    @Inject
    private Provider<XWikiContext> contextProvider;

    @Inject
    private ShortcutCatalog catalog;

    @Inject
    private ShortcutResolver resolver;

    @Inject
    @Named("document")
    private UserReferenceResolver<DocumentReference> userReferenceResolver;

    @Inject
    private Logger logger;

    @Override
    public List<ShortcutReference> getStoredFavorites(DocumentReference user)
    {
        if (user == null) {
            return List.of();
        }
        XWikiContext xcontext = this.contextProvider.get();
        try {
            XWikiDocument profile = xcontext.getWiki().getDocument(user, xcontext);
            return parse(profile.getXObject(AppLauncherModel.USER_FAVORITES_CLASS), user);
        } catch (XWikiException e) {
            this.logger.warn("Failed to read the favorites of user [{}]. Root cause: [{}]", user,
                ExceptionUtils.getRootCauseMessage(e));
            return List.of();
        }
    }

    @Override
    public List<Shortcut> getDisplayedFavorites(DocumentReference user)
    {
        return display(getStoredFavorites(user), user);
    }

    @Override
    public List<Shortcut> setFavorites(DocumentReference user, List<ShortcutReference> references)
        throws AppLauncherException
    {
        XWikiContext xcontext = this.contextProvider.get();
        if (user == null || !user.equals(xcontext.getUserReference())) {
            throw new AppLauncherException(Reason.FORBIDDEN,
                String.format("The favorites of user [%s] can only be modified by that user.", user));
        }
        Set<ShortcutReference> kept = new LinkedHashSet<>();
        references.stream().filter(this::isKnown).forEach(kept::add);
        // Archived favorites are not displayed, so the user cannot send them back: keep them for when they are
        // restored.
        getStoredFavorites(user).stream().filter(this::isArchived).forEach(kept::add);
        List<ShortcutReference> stored = new ArrayList<>(getMissingDefaults(kept));
        stored.addAll(kept);
        save(user, stored, xcontext);
        return display(stored, user);
    }

    private void save(DocumentReference user, List<ShortcutReference> stored, XWikiContext xcontext)
        throws AppLauncherException
    {
        try {
            XWikiDocument profile = xcontext.getWiki().getDocument(user, xcontext);
            if (profile.isNew()) {
                throw new AppLauncherException(Reason.NOT_FOUND,
                    String.format("The profile of user [%s] does not exist.", user));
            }
            profile = profile.clone();
            BaseObject favorites = profile.getXObject(AppLauncherModel.USER_FAVORITES_CLASS);
            if (favorites == null) {
                favorites = profile.newXObject(AppLauncherModel.USER_FAVORITES_CLASS, xcontext);
            }
            String value = stored.stream().map(ShortcutReference::serialize).collect(Collectors.joining(SEPARATOR));
            favorites.setLargeStringValue(AppLauncherModel.FAVORITES_SHORTCUTS, value);
            favorites.setIntValue(AppLauncherModel.FAVORITES_FORMAT_VERSION, AppLauncherModel.FAVORITES_FORMAT);
            UserReference author = this.userReferenceResolver.resolve(user);
            DocumentAuthors authors = profile.getAuthors();
            authors.setOriginalMetadataAuthor(author);
            authors.setEffectiveMetadataAuthor(author);
            xcontext.getWiki().saveDocument(profile, SAVE_COMMENT, true, xcontext);
        } catch (XWikiException e) {
            throw new AppLauncherException(Reason.ERROR,
                String.format("Failed to save the favorites of user [%s].", user), e);
        }
    }

    private List<Shortcut> display(List<ShortcutReference> stored, DocumentReference user)
    {
        List<ShortcutReference> references = new ArrayList<>(getMissingDefaults(stored));
        references.addAll(stored);
        return this.resolver.resolve(references, user);
    }

    /**
     * @return the references of the default shortcuts that are not in the given references, in catalog order
     */
    private List<ShortcutReference> getMissingDefaults(Collection<ShortcutReference> references)
    {
        Set<ShortcutReference> present = new HashSet<>(references);
        return this.catalog.getDefaultShortcuts().stream()
            .map(shortcut -> new ShortcutReference(AppShortcutSource.HINT, shortcut.id()))
            .filter(reference -> !present.contains(reference)).toList();
    }

    /**
     * @return {@code true} if the reference targets a shortcut of the catalog, archived or not: archived shortcuts are
     *     kept so that they come back if they are restored. Other sources are not supported yet.
     */
    private boolean isKnown(ShortcutReference reference)
    {
        return AppShortcutSource.HINT.equals(reference.source())
            && this.catalog.getShortcut(reference.id()).isPresent();
    }

    private boolean isArchived(ShortcutReference reference)
    {
        return AppShortcutSource.HINT.equals(reference.source())
            && this.catalog.getShortcut(reference.id()).map(Shortcut::archived).orElse(false);
    }

    private List<ShortcutReference> parse(BaseObject favorites, DocumentReference user)
    {
        if (favorites == null) {
            return List.of();
        }
        int formatVersion =
            favorites.getIntValue(AppLauncherModel.FAVORITES_FORMAT_VERSION, AppLauncherModel.FAVORITES_FORMAT);
        if (formatVersion != AppLauncherModel.FAVORITES_FORMAT) {
            this.logger.warn("Unsupported format version [{}] of the favorites of user [{}]: read as version [{}].",
                formatVersion, user, AppLauncherModel.FAVORITES_FORMAT);
        }
        List<ShortcutReference> references = new ArrayList<>();
        String value = StringUtils.defaultString(favorites.getLargeStringValue(AppLauncherModel.FAVORITES_SHORTCUTS));
        for (String part : StringUtils.split(value, SEPARATOR)) {
            String serialized = part.strip();
            if (!serialized.isEmpty()) {
                try {
                    references.add(ShortcutReference.parse(serialized));
                } catch (IllegalArgumentException e) {
                    this.logger.debug("Ignoring the invalid favorite [{}] of user [{}].", serialized, user);
                }
            }
        }
        return references;
    }
}
