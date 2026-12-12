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

import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.regex.Pattern;

import javax.inject.Inject;
import javax.inject.Provider;
import javax.inject.Singleton;

import org.apache.commons.lang3.StringUtils;
import org.xwiki.component.annotation.Component;
import org.xwiki.contrib.applauncher.Category;
import org.xwiki.contrib.applauncher.Label;
import org.xwiki.localization.ContextualLocalizationManager;
import org.xwiki.model.reference.DocumentReference;
import org.xwiki.model.reference.LocalDocumentReference;

import com.xpn.xwiki.XWikiContext;
import com.xpn.xwiki.XWikiException;
import com.xpn.xwiki.doc.XWikiAttachment;
import com.xpn.xwiki.doc.XWikiDocument;
import com.xpn.xwiki.objects.BaseObject;

/**
 * Checks the rules of the catalog (shortcuts, categories, labels and logos) before data is saved or deleted.
 *
 * @version $Id$
 * @since 1.0.0
 */
@Component(roles = CatalogValidator.class)
@Singleton
public class CatalogValidator
{
    /**
     * Maximum length of a shortcut name or a category label.
     */
    public static final int MAX_NAME_LENGTH = 60;

    /**
     * Maximum length of the text of a label.
     */
    public static final int MAX_LABEL_LENGTH = 20;

    /**
     * Maximum length of a shortcut description.
     */
    public static final int MAX_DESCRIPTION_LENGTH = 200;

    /**
     * Maximum size of a logo, in bytes.
     */
    public static final int MAX_LOGO_SIZE = 512 * 1024;

    private static final String ICON_EXTENSIONS = "(png|jpg|jpeg|webp)";

    private static final String KEY_PREFIX = "applauncher.validation.";

    private static final String MULTIPLE_OBJECTS_KEY = KEY_PREFIX + "multipleObjects";

    /**
     * Image formats accepted as logos, recognized by their extension and their first bytes.
     */
    private enum ImageFormat
    {
        PNG(Set.of("png"), new byte[] { (byte) 0x89, 'P', 'N', 'G', '\r', '\n', 0x1A, '\n' }),
        JPEG(Set.of("jpg", "jpeg"), new byte[] { (byte) 0xFF, (byte) 0xD8, (byte) 0xFF }),
        WEBP(Set.of("webp"), new byte[] { 'R', 'I', 'F', 'F' });

        private static final byte[] WEBP_FORMAT = { 'W', 'E', 'B', 'P' };

        private static final int WEBP_FORMAT_OFFSET = 8;

        private final Set<String> extensions;

        private final byte[] signature;

        ImageFormat(Set<String> extensions, byte[] signature)
        {
            this.extensions = extensions;
            this.signature = signature;
        }

        static Optional<ImageFormat> fromExtension(String extension)
        {
            return Arrays.stream(values()).filter(format -> format.extensions.contains(extension)).findFirst();
        }

        boolean matches(byte[] header)
        {
            boolean matches = header.length >= this.signature.length
                && Arrays.equals(header, 0, this.signature.length, this.signature, 0, this.signature.length);
            if (matches && this == WEBP) {
                int end = WEBP_FORMAT_OFFSET + WEBP_FORMAT.length;
                matches = header.length >= end
                    && Arrays.equals(header, WEBP_FORMAT_OFFSET, end, WEBP_FORMAT, 0, WEBP_FORMAT.length);
            }
            return matches;
        }
    }

    private static final int HEADER_LENGTH = 12;

    @Inject
    private CatalogStore store;

    @Inject
    private Provider<XWikiContext> contextProvider;

    @Inject
    private ContextualLocalizationManager localization;

    /**
     * @param document a document about to be saved
     * @return the rules broken by the document, empty if it can be saved or isn't part of the catalog
     */
    public List<CatalogError> validateSave(XWikiDocument document)
    {
        DocumentReference reference = document.getDocumentReference();
        if (AppLauncherModel.isInSpace(reference, AppLauncherModel.SHORTCUTS_SPACE)) {
            return validateShortcut(document);
        } else if (AppLauncherModel.isInSpace(reference, AppLauncherModel.CATEGORIES_SPACE)) {
            return validateCategory(document);
        } else if (AppLauncherModel.isInSpace(reference, AppLauncherModel.LABELS_SPACE)) {
            return validateLabel(document);
        } else if (AppLauncherModel.isUnderSpace(reference, AppLauncherModel.MEDIA_SPACE)) {
            return validateLogos(document);
        }
        return List.of();
    }

    /**
     * @param reference a document about to be deleted
     * @return the rules broken by the deletion, empty if the document can be deleted
     */
    public List<CatalogError> validateDeletion(DocumentReference reference)
    {
        if (AppLauncherModel.isInSpace(reference, AppLauncherModel.CATEGORIES_SPACE)) {
            return checkCategoryIsEmpty(reference);
        } else if (AppLauncherModel.isInSpace(reference, AppLauncherModel.LABELS_SPACE)) {
            return checkLabelIsUnused(reference);
        }
        return List.of();
    }

    /**
     * @param error a broken rule
     * @return the message describing it, in the current locale
     */
    public String getMessage(CatalogError error)
    {
        String message =
            this.localization.getTranslationPlain(error.translationKey(), error.parameters().toArray());
        return message != null ? message : error.translationKey();
    }

    private List<CatalogError> validateShortcut(XWikiDocument document)
    {
        List<BaseObject> objects = getObjects(document, AppLauncherModel.SHORTCUT_CLASS);
        if (objects.isEmpty()) {
            return List.of();
        }
        List<CatalogError> errors = new ArrayList<>();
        if (objects.size() > 1) {
            errors.add(CatalogError.of(MULTIPLE_OBJECTS_KEY));
        }
        BaseObject shortcut = objects.get(0);
        String id = document.getDocumentReference().getName();
        checkId(id, errors);
        checkName(shortcut.getStringValue(AppLauncherModel.SHORTCUT_NAME), errors);
        if (StringUtils.length(shortcut.getLargeStringValue(AppLauncherModel.SHORTCUT_DESCRIPTION))
            > MAX_DESCRIPTION_LENGTH) {
            errors.add(CatalogError.of(KEY_PREFIX + "shortcut.description.length", MAX_DESCRIPTION_LENGTH));
        }
        ShortcutUrls.check(shortcut.getStringValue(AppLauncherModel.SHORTCUT_URL)).ifPresent(errors::add);
        checkShortcutCategory(document, shortcut, errors);
        checkShortcutLabel(document, shortcut, errors);
        String icon = shortcut.getStringValue(AppLauncherModel.SHORTCUT_ICON);
        if (StringUtils.isNotEmpty(icon) && !Pattern.matches(Pattern.quote(id) + "\\." + ICON_EXTENSIONS, icon)) {
            errors.add(CatalogError.of(KEY_PREFIX + "shortcut.icon.invalid", id));
        }
        return errors;
    }

    private void checkShortcutCategory(XWikiDocument document, BaseObject shortcut, List<CatalogError> errors)
    {
        String categoryId = StringUtils.trimToEmpty(shortcut.getStringValue(AppLauncherModel.SHORTCUT_CATEGORY));
        if (categoryId.isEmpty()) {
            errors.add(CatalogError.of(KEY_PREFIX + "shortcut.category.missing"));
            return;
        }
        Optional<Category> category = getCatalog(document.getDocumentReference()).getCategory(categoryId);
        if (category.isEmpty()) {
            errors.add(CatalogError.of(KEY_PREFIX + "shortcut.category.unknown", categoryId));
        } else if (category.get().archived() && shortcut.getIntValue(AppLauncherModel.ARCHIVED) != 1) {
            // An archived shortcut may stay in an archived category, so that it can still be edited.
            errors.add(CatalogError.of(KEY_PREFIX + "shortcut.category.archived", category.get().label()));
        }
    }

    private void checkShortcutLabel(XWikiDocument document, BaseObject shortcut, List<CatalogError> errors)
    {
        String labelId = StringUtils.trimToEmpty(shortcut.getStringValue(AppLauncherModel.SHORTCUT_LABEL));
        if (labelId.isEmpty()) {
            return;
        }
        Optional<Label> label = getCatalog(document.getDocumentReference()).getLabel(labelId);
        if (label.isEmpty()) {
            errors.add(CatalogError.of(KEY_PREFIX + "shortcut.label.unknown", labelId));
        } else if (label.get().archived() && shortcut.getIntValue(AppLauncherModel.ARCHIVED) != 1) {
            // An archived shortcut may keep an archived label, so that it can still be edited.
            errors.add(CatalogError.of(KEY_PREFIX + "shortcut.label.archived", label.get().text()));
        }
    }

    private List<CatalogError> validateLabel(XWikiDocument document)
    {
        List<BaseObject> objects = getObjects(document, AppLauncherModel.LABEL_CLASS);
        if (objects.isEmpty()) {
            return List.of();
        }
        List<CatalogError> errors = new ArrayList<>();
        if (objects.size() > 1) {
            errors.add(CatalogError.of(MULTIPLE_OBJECTS_KEY));
        }
        BaseObject label = objects.get(0);
        checkId(document.getDocumentReference().getName(), errors);
        int length = StringUtils.trimToEmpty(label.getStringValue(AppLauncherModel.LABEL_TEXT)).length();
        if (length < 1 || length > MAX_LABEL_LENGTH) {
            errors.add(CatalogError.of(KEY_PREFIX + "label.length", MAX_LABEL_LENGTH));
        }
        if (label.getIntValue(AppLauncherModel.ARCHIVED) == 1) {
            errors.addAll(checkLabelIsUnused(document.getDocumentReference()));
        }
        return errors;
    }

    private List<CatalogError> checkLabelIsUnused(DocumentReference labelReference)
    {
        long count = getCatalog(labelReference).countActiveShortcutsWithLabel(labelReference.getName());
        if (count > 0) {
            return List.of(CatalogError.of(KEY_PREFIX + "label.inUse", count));
        }
        return List.of();
    }

    private List<CatalogError> validateCategory(XWikiDocument document)
    {
        List<BaseObject> objects = getObjects(document, AppLauncherModel.CATEGORY_CLASS);
        if (objects.isEmpty()) {
            return List.of();
        }
        List<CatalogError> errors = new ArrayList<>();
        if (objects.size() > 1) {
            errors.add(CatalogError.of(MULTIPLE_OBJECTS_KEY));
        }
        BaseObject category = objects.get(0);
        checkId(document.getDocumentReference().getName(), errors);
        checkName(category.getStringValue(AppLauncherModel.CATEGORY_LABEL), errors);
        if (category.getIntValue(AppLauncherModel.ARCHIVED) == 1) {
            errors.addAll(checkCategoryIsEmpty(document.getDocumentReference()));
        }
        return errors;
    }

    private List<CatalogError> checkCategoryIsEmpty(DocumentReference categoryReference)
    {
        long count = getCatalog(categoryReference).countActiveShortcuts(categoryReference.getName());
        if (count > 0) {
            return List.of(CatalogError.of(KEY_PREFIX + "category.notEmpty", count));
        }
        return List.of();
    }

    private List<CatalogError> validateLogos(XWikiDocument document)
    {
        XWikiDocument original = document.getOriginalDocument();
        List<CatalogError> errors = new ArrayList<>();
        for (XWikiAttachment attachment : document.getAttachmentList()) {
            String fileName = attachment.getFilename();
            boolean unchanged = original != null && original.getAttachment(fileName) != null
                && !attachment.isContentDirty();
            if (!unchanged) {
                checkLogo(attachment, errors);
            }
        }
        return errors;
    }

    private void checkLogo(XWikiAttachment attachment, List<CatalogError> errors)
    {
        String fileName = attachment.getFilename();
        String extension = StringUtils.substringAfterLast(fileName, '.').toLowerCase(Locale.ROOT);
        Optional<ImageFormat> format = ImageFormat.fromExtension(extension);
        if (format.isEmpty()) {
            errors.add(CatalogError.of(KEY_PREFIX + "logo.type", fileName));
        } else if (attachment.getLongSize() > MAX_LOGO_SIZE) {
            errors.add(CatalogError.of(KEY_PREFIX + "logo.size", fileName, MAX_LOGO_SIZE / 1024));
        } else if (!format.get().matches(readHeader(attachment))) {
            errors.add(CatalogError.of(KEY_PREFIX + "logo.content", fileName));
        }
    }

    private byte[] readHeader(XWikiAttachment attachment)
    {
        try (InputStream content = attachment.getContentInputStream(this.contextProvider.get())) {
            return content.readNBytes(HEADER_LENGTH);
        } catch (IOException | XWikiException e) {
            // Unreadable content is reported as not matching the extension.
            return new byte[0];
        }
    }

    private void checkId(String id, List<CatalogError> errors)
    {
        if (!AppLauncherModel.ID_PATTERN.matcher(id).matches()) {
            errors.add(CatalogError.of(KEY_PREFIX + "id.invalid", id));
        }
    }

    private void checkName(String name, List<CatalogError> errors)
    {
        int length = StringUtils.trimToEmpty(name).length();
        if (length < 1 || length > MAX_NAME_LENGTH) {
            errors.add(CatalogError.of(KEY_PREFIX + "name.length", MAX_NAME_LENGTH));
        }
    }

    private List<BaseObject> getObjects(XWikiDocument document, LocalDocumentReference classReference)
    {
        return document.getXObjects(classReference).stream().filter(Objects::nonNull).toList();
    }

    private CatalogSnapshot getCatalog(DocumentReference reference)
    {
        return this.store.getCatalog(reference.getWikiReference().getName());
    }
}
