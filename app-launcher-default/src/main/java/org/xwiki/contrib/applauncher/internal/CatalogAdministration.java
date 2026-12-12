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

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Date;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.Set;

import javax.inject.Inject;
import javax.inject.Named;
import javax.inject.Provider;
import javax.inject.Singleton;

import org.apache.commons.lang3.StringUtils;
import org.xwiki.component.annotation.Component;
import org.xwiki.model.document.DocumentAuthors;
import org.xwiki.model.reference.DocumentReference;
import org.xwiki.model.reference.WikiReference;
import org.xwiki.rendering.syntax.Syntax;
import org.xwiki.security.authorization.AccessDeniedException;
import org.xwiki.security.authorization.ContextualAuthorizationManager;
import org.xwiki.security.authorization.Right;
import org.xwiki.user.UserReference;
import org.xwiki.user.UserReferenceResolver;

import com.xpn.xwiki.XWikiContext;
import com.xpn.xwiki.XWikiException;
import com.xpn.xwiki.doc.XWikiAttachment;
import com.xpn.xwiki.doc.XWikiDocument;
import com.xpn.xwiki.objects.BaseObject;

/**
 * Modifies the catalog on behalf of an administrator: creates, updates, archives and deletes shortcuts, categories and
 * labels, and manages the logos.
 * <p>
 * Every operation checks that the current user has the administration right on the current wiki, and validates the
 * data with {@link CatalogValidator} before saving anything, so that errors can be reported cleanly.
 *
 * @version $Id$
 * @since 1.0.0
 */
@Component(roles = CatalogAdministration.class)
@Singleton
@SuppressWarnings("checkstyle:ClassFanOutComplexity")
public class CatalogAdministration
{
    private static final String KEY_PREFIX = "applauncher.administration.";

    private static final String COMMENT_PREFIX = "AppLauncher: ";

    private static final String MEDIA_TITLE = "App Launcher logos";

    @Inject
    private Provider<XWikiContext> contextProvider;

    @Inject
    private ContextualAuthorizationManager authorization;

    @Inject
    private CatalogValidator validator;

    @Inject
    private CatalogStore store;

    @Inject
    @Named("document")
    private UserReferenceResolver<DocumentReference> userReferenceResolver;

    /**
     * @return whether the current user can administrate the catalog of the current wiki
     */
    public boolean hasAccess()
    {
        return this.authorization.hasAccess(Right.ADMIN, getWikiReference());
    }

    /**
     * Creates or updates a shortcut.
     *
     * @param input the values entered by the administrator
     * @param creation {@code true} to create a new shortcut, {@code false} to update an existing one
     * @param logo the new logo, if one was uploaded
     * @param removeLogo whether to remove the current logo (ignored when a new logo is uploaded)
     * @return the result of the operation
     * @throws AccessDeniedException if the current user cannot administrate the catalog
     * @throws XWikiException if the data cannot be read or saved
     * @throws IOException if the content of the logo cannot be read
     */
    public AdministrationResult saveShortcut(ShortcutInput input, boolean creation, Optional<LogoInput> logo,
        boolean removeLogo) throws AccessDeniedException, XWikiException, IOException
    {
        checkAccess();
        Optional<XWikiDocument> loaded = loadForSave(CatalogEntryType.SHORTCUT, input.id(), creation);
        if (loaded.isEmpty()) {
            return entryError(CatalogEntryType.SHORTCUT, input.id(), creation);
        }
        if (logo.isPresent() && !AppLauncherModel.LOGO_EXTENSIONS.contains(getExtension(logo.get().fileName()))) {
            return AdministrationResult
                .failure(CatalogError.of("applauncher.validation.logo.type", logo.get().fileName()));
        }
        XWikiDocument document = loaded.get();
        XWikiContext xcontext = this.contextProvider.get();
        BaseObject shortcut = getOrCreateObject(document, CatalogEntryType.SHORTCUT, xcontext);
        shortcut.setStringValue(AppLauncherModel.SHORTCUT_NAME, input.name());
        shortcut.setLargeStringValue(AppLauncherModel.SHORTCUT_DESCRIPTION, input.description());
        shortcut.setStringValue(AppLauncherModel.SHORTCUT_CATEGORY, input.categoryId());
        shortcut.setStringValue(AppLauncherModel.SHORTCUT_URL, input.url());
        shortcut.setIntValue(AppLauncherModel.SHORTCUT_BY_DEFAULT, toInt(input.byDefault()));
        shortcut.setIntValue(AppLauncherModel.SHORTCUT_RECOMMENDED, toInt(input.recommended()));
        shortcut.setStringValue(AppLauncherModel.SHORTCUT_LABEL, input.labelId());
        shortcut.setIntValue(AppLauncherModel.ARCHIVED, toInt(input.archived()));
        if (creation) {
            shortcut.setDateValue(AppLauncherModel.SHORTCUT_CREATION_DATE, new Date());
        }
        XWikiDocument media = updateLogo(shortcut, input.id(), logo, removeLogo, xcontext);

        prepare(document, input.name(), xcontext);
        List<CatalogError> errors = new ArrayList<>(this.validator.validateSave(document));
        if (media != null) {
            errors.addAll(this.validator.validateSave(media));
        }
        if (!errors.isEmpty()) {
            return new AdministrationResult(errors);
        }
        if (media != null) {
            prepare(media, null, xcontext);
            xcontext.getWiki().saveDocument(media, COMMENT_PREFIX + "logo of shortcut " + input.id(), xcontext);
        }
        save(document, creation ? "shortcut created" : "shortcut updated", xcontext);
        return AdministrationResult.SUCCESS;
    }

    /**
     * Creates or updates a category.
     *
     * @param input the values entered by the administrator
     * @param creation {@code true} to create a new category, {@code false} to update an existing one
     * @return the result of the operation
     * @throws AccessDeniedException if the current user cannot administrate the catalog
     * @throws XWikiException if the data cannot be read or saved
     */
    public AdministrationResult saveCategory(CategoryInput input, boolean creation)
        throws AccessDeniedException, XWikiException
    {
        checkAccess();
        Optional<XWikiDocument> loaded = loadForSave(CatalogEntryType.CATEGORY, input.id(), creation);
        if (loaded.isEmpty()) {
            return entryError(CatalogEntryType.CATEGORY, input.id(), creation);
        }
        XWikiDocument document = loaded.get();
        XWikiContext xcontext = this.contextProvider.get();
        BaseObject category = getOrCreateObject(document, CatalogEntryType.CATEGORY, xcontext);
        category.setStringValue(AppLauncherModel.CATEGORY_LABEL, input.label());
        category.setIntValue(AppLauncherModel.CATEGORY_ORDER, input.order());
        category.setIntValue(AppLauncherModel.ARCHIVED, toInt(input.archived()));

        prepare(document, input.label(), xcontext);
        List<CatalogError> errors = this.validator.validateSave(document);
        if (!errors.isEmpty()) {
            return new AdministrationResult(errors);
        }
        save(document, creation ? "category created" : "category updated", xcontext);
        return AdministrationResult.SUCCESS;
    }

    /**
     * Creates or updates a label.
     *
     * @param input the values entered by the administrator
     * @param creation {@code true} to create a new label, {@code false} to update an existing one
     * @return the result of the operation
     * @throws AccessDeniedException if the current user cannot administrate the catalog
     * @throws XWikiException if the data cannot be read or saved
     */
    public AdministrationResult saveLabel(LabelInput input, boolean creation)
        throws AccessDeniedException, XWikiException
    {
        checkAccess();
        Optional<XWikiDocument> loaded = loadForSave(CatalogEntryType.LABEL, input.id(), creation);
        if (loaded.isEmpty()) {
            return entryError(CatalogEntryType.LABEL, input.id(), creation);
        }
        XWikiDocument document = loaded.get();
        XWikiContext xcontext = this.contextProvider.get();
        BaseObject label = getOrCreateObject(document, CatalogEntryType.LABEL, xcontext);
        label.setStringValue(AppLauncherModel.LABEL_TEXT, input.text());
        label.setIntValue(AppLauncherModel.ARCHIVED, toInt(input.archived()));

        prepare(document, input.text(), xcontext);
        List<CatalogError> errors = this.validator.validateSave(document);
        if (!errors.isEmpty()) {
            return new AdministrationResult(errors);
        }
        save(document, creation ? "label created" : "label updated", xcontext);
        return AdministrationResult.SUCCESS;
    }

    /**
     * @return the number of days during which a new shortcut is announced as new
     * @throws AccessDeniedException if the current user cannot administrate the catalog
     */
    public int getNewDuration() throws AccessDeniedException
    {
        checkAccess();
        return this.store.getCatalog(this.contextProvider.get().getWikiId()).newDuration();
    }

    /**
     * Sets the number of days during which a new shortcut is announced as new.
     *
     * @param days the number of days, 0 to never announce a shortcut as new
     * @return the result of the operation
     * @throws AccessDeniedException if the current user cannot administrate the catalog
     * @throws XWikiException if the settings cannot be read or saved
     */
    public AdministrationResult saveSettings(int days) throws AccessDeniedException, XWikiException
    {
        checkAccess();
        if (days < 0 || days > AppLauncherModel.MAX_NEW_DURATION) {
            return AdministrationResult
                .failure(CatalogError.of(KEY_PREFIX + "settings.duration", AppLauncherModel.MAX_NEW_DURATION));
        }
        XWikiContext xcontext = this.contextProvider.get();
        DocumentReference reference = new DocumentReference(AppLauncherModel.SETTINGS_DOCUMENT, getWikiReference());
        XWikiDocument document = xcontext.getWiki().getDocument(reference, xcontext).clone();
        BaseObject settings = document.getXObject(AppLauncherModel.SETTINGS_CLASS);
        if (settings == null) {
            settings = document.newXObject(AppLauncherModel.SETTINGS_CLASS, xcontext);
        }
        settings.setIntValue(AppLauncherModel.SETTINGS_NEW_DURATION, days);
        prepare(document, "App Launcher settings", xcontext);
        save(document, "settings updated", xcontext);
        return AdministrationResult.SUCCESS;
    }

    /**
     * Archives or restores an entry of the catalog.
     *
     * @param type the type of entry
     * @param id the identifier of the entry
     * @param archived {@code true} to archive the entry, {@code false} to restore it
     * @return the result of the operation
     * @throws AccessDeniedException if the current user cannot administrate the catalog
     * @throws XWikiException if the data cannot be read or saved
     */
    public AdministrationResult setArchived(CatalogEntryType type, String id, boolean archived)
        throws AccessDeniedException, XWikiException
    {
        checkAccess();
        Optional<XWikiDocument> loaded = loadForSave(type, id, false);
        if (loaded.isEmpty()) {
            return entryError(type, id, false);
        }
        XWikiDocument document = loaded.get();
        XWikiContext xcontext = this.contextProvider.get();
        document.getXObject(type.getClassReference()).setIntValue(AppLauncherModel.ARCHIVED, toInt(archived));

        prepare(document, null, xcontext);
        List<CatalogError> errors = this.validator.validateSave(document);
        if (!errors.isEmpty()) {
            return new AdministrationResult(errors);
        }
        save(document, type.getName() + (archived ? " archived" : " restored"), xcontext);
        return AdministrationResult.SUCCESS;
    }

    /**
     * Deletes an entry of the catalog, and its logo for a shortcut.
     *
     * @param type the type of entry
     * @param id the identifier of the entry
     * @return the result of the operation
     * @throws AccessDeniedException if the current user cannot administrate the catalog
     * @throws XWikiException if the data cannot be read or deleted
     */
    public AdministrationResult delete(CatalogEntryType type, String id) throws AccessDeniedException, XWikiException
    {
        checkAccess();
        Optional<XWikiDocument> loaded = loadForSave(type, id, false);
        if (loaded.isEmpty()) {
            return entryError(type, id, false);
        }
        XWikiDocument document = loaded.get();
        List<CatalogError> errors = this.validator.validateDeletion(document.getDocumentReference());
        if (!errors.isEmpty()) {
            return new AdministrationResult(errors);
        }
        XWikiContext xcontext = this.contextProvider.get();
        xcontext.getWiki().deleteDocument(document, xcontext);
        if (type == CatalogEntryType.SHORTCUT) {
            XWikiDocument media = getMediaDocument(xcontext);
            if (!media.isNew() && removeLogos(media, id)) {
                prepare(media, null, xcontext);
                xcontext.getWiki().saveDocument(media, COMMENT_PREFIX + "logo of deleted shortcut " + id, xcontext);
            }
        }
        return AdministrationResult.SUCCESS;
    }

    /**
     * Proposes an identifier for a new entry, derived from its name and not used yet.
     *
     * @param type the type of entry
     * @param name the name entered by the administrator
     * @return the proposed identifier, or an empty string if the name doesn't contain enough letters or digits
     * @throws AccessDeniedException if the current user cannot administrate the catalog
     * @throws XWikiException if the existence of a page cannot be checked
     */
    public String proposeId(CatalogEntryType type, String name) throws AccessDeniedException, XWikiException
    {
        checkAccess();
        XWikiContext xcontext = this.contextProvider.get();
        CatalogSnapshot catalog = this.store.getCatalog(xcontext.getWikiId());
        Set<String> taken = new HashSet<>();
        switch (type) {
            case SHORTCUT -> catalog.getShortcuts(true).forEach(shortcut -> taken.add(shortcut.id()));
            case CATEGORY -> catalog.getCategories(true).forEach(category -> taken.add(category.id()));
            default -> catalog.getLabels(true).forEach(label -> taken.add(label.id()));
        }
        String id = CatalogIds.fromName(name);
        String candidate = CatalogIds.makeUnique(id, taken::contains);
        // A page may exist without being part of the catalog (invalid data): its name is taken anyway.
        while (!candidate.isEmpty() && xcontext.getWiki()
            .exists(new DocumentReference(xcontext.getWikiId(), type.getSpace(), candidate), xcontext)) {
            taken.add(candidate);
            candidate = CatalogIds.makeUnique(id, taken::contains);
        }
        return candidate;
    }

    private void checkAccess() throws AccessDeniedException
    {
        this.authorization.checkAccess(Right.ADMIN, getWikiReference());
    }

    private WikiReference getWikiReference()
    {
        return new WikiReference(this.contextProvider.get().getWikiId());
    }

    /**
     * @return a copy of the entry document that can be modified, or an empty optional if the identifier is invalid,
     *     if the entry already exists when creating it, or if it doesn't exist when updating it
     */
    private Optional<XWikiDocument> loadForSave(CatalogEntryType type, String id, boolean creation)
        throws XWikiException
    {
        if (!AppLauncherModel.ID_PATTERN.matcher(StringUtils.defaultString(id)).matches()) {
            return Optional.empty();
        }
        XWikiContext xcontext = this.contextProvider.get();
        DocumentReference reference = new DocumentReference(xcontext.getWikiId(), type.getSpace(), id);
        XWikiDocument document = xcontext.getWiki().getDocument(reference, xcontext).clone();
        boolean exists = !document.isNew() && document.getXObject(type.getClassReference()) != null;
        if (creation ? !document.isNew() : !exists) {
            return Optional.empty();
        }
        return Optional.of(document);
    }

    private AdministrationResult entryError(CatalogEntryType type, String id, boolean creation)
    {
        if (!AppLauncherModel.ID_PATTERN.matcher(StringUtils.defaultString(id)).matches()) {
            return AdministrationResult.failure(CatalogError.of("applauncher.validation.id.invalid", id));
        }
        String error = creation ? "exists" : "notFound";
        return AdministrationResult.failure(CatalogError.of(KEY_PREFIX + type.getName() + '.' + error, id));
    }

    private BaseObject getOrCreateObject(XWikiDocument document, CatalogEntryType type, XWikiContext xcontext)
        throws XWikiException
    {
        BaseObject object = document.getXObject(type.getClassReference());
        return object != null ? object : document.newXObject(type.getClassReference(), xcontext);
    }

    private XWikiDocument getMediaDocument(XWikiContext xcontext) throws XWikiException
    {
        DocumentReference reference = new DocumentReference(AppLauncherModel.MEDIA_DOCUMENT, getWikiReference());
        XWikiDocument media = xcontext.getWiki().getDocument(reference, xcontext).clone();
        if (media.isNew()) {
            media.setTitle(MEDIA_TITLE);
        }
        return media;
    }

    /**
     * Applies the logo change requested for a shortcut to the media page and to the shortcut object.
     *
     * @return the modified media page, or {@code null} if it is unchanged
     */
    private XWikiDocument updateLogo(BaseObject shortcut, String id, Optional<LogoInput> logo, boolean removeLogo,
        XWikiContext xcontext) throws XWikiException, IOException
    {
        if (logo.isPresent()) {
            String iconName = id + '.' + getExtension(logo.get().fileName());
            XWikiDocument media = getMediaDocument(xcontext);
            removeLogos(media, id);
            media.setAttachment(iconName, new ByteArrayInputStream(logo.get().content()), xcontext);
            shortcut.setStringValue(AppLauncherModel.SHORTCUT_ICON, iconName);
            return media;
        }
        if (removeLogo) {
            shortcut.setStringValue(AppLauncherModel.SHORTCUT_ICON, "");
            XWikiDocument media = getMediaDocument(xcontext);
            return removeLogos(media, id) ? media : null;
        }
        return null;
    }

    private static String getExtension(String fileName)
    {
        return StringUtils.substringAfterLast(fileName, '.').toLowerCase(Locale.ROOT);
    }

    /**
     * Removes the logos of a shortcut, whatever their extension.
     *
     * @return whether a logo was removed
     */
    private boolean removeLogos(XWikiDocument media, String shortcutId)
    {
        boolean removed = false;
        for (XWikiAttachment attachment : new ArrayList<>(media.getAttachmentList())) {
            String fileName = attachment.getFilename();
            if (fileName.equals(shortcutId + '.' + StringUtils.substringAfterLast(fileName, '.'))
                && AppLauncherModel.LOGO_EXTENSIONS.contains(getExtension(fileName))) {
                media.removeAttachment(attachment);
                removed = true;
            }
        }
        return removed;
    }

    /**
     * Sets the metadata of a catalog page: hidden, title, syntax and authors.
     */
    private void prepare(XWikiDocument document, String title, XWikiContext xcontext)
    {
        if (title != null) {
            document.setTitle(title);
        }
        document.setHidden(true);
        UserReference user = this.userReferenceResolver.resolve(xcontext.getUserReference());
        DocumentAuthors authors = document.getAuthors();
        authors.setOriginalMetadataAuthor(user);
        authors.setEffectiveMetadataAuthor(user);
        if (document.isNew()) {
            document.setSyntax(Syntax.XWIKI_2_1);
            authors.setCreator(user);
            authors.setContentAuthor(user);
        }
    }

    private void save(XWikiDocument document, String comment, XWikiContext xcontext) throws XWikiException
    {
        xcontext.getWiki().saveDocument(document, COMMENT_PREFIX + comment, xcontext);
    }

    private static int toInt(boolean value)
    {
        return value ? 1 : 0;
    }
}
