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

import java.util.List;
import java.util.Set;
import java.util.regex.Pattern;

import org.xwiki.model.reference.DocumentReference;
import org.xwiki.model.reference.EntityReference;
import org.xwiki.model.reference.LocalDocumentReference;

/**
 * Location and structure of the catalog data stored in the wiki.
 *
 * @version $Id$
 * @since 1.0.0
 */
public final class AppLauncherModel
{
    /**
     * The root space of the extension.
     */
    public static final String ROOT_SPACE = "AppLauncher";

    /**
     * The space holding the catalog data, readable by administrators only.
     */
    public static final List<String> DATA_SPACE = List.of(ROOT_SPACE, "Data");

    /**
     * The space holding one page per shortcut, named after the shortcut identifier.
     */
    public static final List<String> SHORTCUTS_SPACE = List.of(ROOT_SPACE, DATA_SPACE.get(1), "Shortcuts");

    /**
     * The space holding one page per category, named after the category identifier.
     */
    public static final List<String> CATEGORIES_SPACE = List.of(ROOT_SPACE, DATA_SPACE.get(1), "Categories");

    /**
     * The space holding one page per label, named after the label identifier.
     */
    public static final List<String> LABELS_SPACE = List.of(ROOT_SPACE, DATA_SPACE.get(1), "Labels");

    /**
     * The space holding the logos, readable by everyone.
     */
    public static final List<String> MEDIA_SPACE = List.of(ROOT_SPACE, "Media");

    /**
     * The page holding the logos as attachments named {@code <shortcut id>.<extension>}.
     */
    public static final LocalDocumentReference MEDIA_DOCUMENT = new LocalDocumentReference(MEDIA_SPACE, "WebHome");

    /**
     * The space holding the XWiki classes, sheets and templates of the extension.
     */
    public static final List<String> CODE_SPACE = List.of(ROOT_SPACE, "Code");

    /**
     * The XWiki class describing a shortcut.
     */
    public static final LocalDocumentReference SHORTCUT_CLASS = new LocalDocumentReference(CODE_SPACE, "ShortcutClass");

    /**
     * The XWiki class describing a shortcut, as a string usable in a query.
     */
    public static final String SHORTCUT_CLASS_NAME = "AppLauncher.Code.ShortcutClass";

    /**
     * The XWiki class describing a category.
     */
    public static final LocalDocumentReference CATEGORY_CLASS = new LocalDocumentReference(CODE_SPACE, "CategoryClass");

    /**
     * The XWiki class describing a category, as a string usable in a query.
     */
    public static final String CATEGORY_CLASS_NAME = "AppLauncher.Code.CategoryClass";

    /**
     * The XWiki class describing a label.
     */
    public static final LocalDocumentReference LABEL_CLASS = new LocalDocumentReference(CODE_SPACE, "LabelClass");

    /**
     * The XWiki class describing a label, as a string usable in a query.
     */
    public static final String LABEL_CLASS_NAME = "AppLauncher.Code.LabelClass";

    /**
     * The XWiki class describing the favorites of a user, whose object is stored on the user profile.
     */
    public static final LocalDocumentReference USER_FAVORITES_CLASS =
        new LocalDocumentReference(CODE_SPACE, "UserFavoritesClass");

    /**
     * User favorites property: the references of the favorite shortcuts, in display order, separated by commas.
     */
    public static final String FAVORITES_SHORTCUTS = "shortcuts";

    /**
     * User favorites property: the version of the format of the stored references.
     */
    public static final String FAVORITES_FORMAT_VERSION = "formatVersion";

    /**
     * The current version of the format of the stored user favorites.
     */
    public static final int FAVORITES_FORMAT = 1;

    /**
     * Shortcut property: displayed name.
     */
    public static final String SHORTCUT_NAME = "name";

    /**
     * Shortcut property: plain text description.
     */
    public static final String SHORTCUT_DESCRIPTION = "description";

    /**
     * Shortcut property: category identifier.
     */
    public static final String SHORTCUT_CATEGORY = "category";

    /**
     * Shortcut property: address of the web application.
     */
    public static final String SHORTCUT_URL = "url";

    /**
     * Shortcut property: file name of the logo in the media page.
     */
    public static final String SHORTCUT_ICON = "icon";

    /**
     * Shortcut property: whether the shortcut is always part of the user favorites.
     */
    public static final String SHORTCUT_BY_DEFAULT = "byDefault";

    /**
     * Shortcut property: whether the shortcut is recommended, that is highlighted to users who remain free to add it.
     */
    public static final String SHORTCUT_RECOMMENDED = "recommended";

    /**
     * Shortcut property: the moment the shortcut was created, set once by the extension.
     */
    public static final String SHORTCUT_CREATION_DATE = "creationDate";

    /**
     * The page holding the settings of the extension.
     */
    public static final LocalDocumentReference SETTINGS_DOCUMENT = new LocalDocumentReference(DATA_SPACE, "Settings");

    /**
     * The XWiki class describing the settings of the extension.
     */
    public static final LocalDocumentReference SETTINGS_CLASS = new LocalDocumentReference(CODE_SPACE, "SettingsClass");

    /**
     * Settings property: the number of days during which a shortcut is announced as new.
     */
    public static final String SETTINGS_NEW_DURATION = "newDuration";

    /**
     * The number of days a shortcut is announced as new when the administrators did not set the duration.
     */
    public static final int DEFAULT_NEW_DURATION = 14;

    /**
     * The longest duration an administrator can set, in days.
     */
    public static final int MAX_NEW_DURATION = 365;

    /**
     * Shortcut, category and label property: whether the entry is archived.
     */
    public static final String ARCHIVED = "archived";

    /**
     * Label property: displayed text.
     */
    public static final String LABEL_TEXT = "text";

    /**
     * Category property: displayed label.
     */
    public static final String CATEGORY_LABEL = "label";

    /**
     * Shortcut property: identifier of the label put on the tile of the shortcut, empty when it has none. It is
     * stored under the same name as the label of a category, in a different class.
     */
    public static final String SHORTCUT_LABEL = CATEGORY_LABEL;

    /**
     * Category property: display order.
     */
    public static final String CATEGORY_ORDER = "order";

    /**
     * File extensions accepted for a logo, in lowercase.
     */
    public static final Set<String> LOGO_EXTENSIONS = Set.of("png", "jpg", "jpeg", "webp");

    /**
     * Valid identifier of a shortcut, a category or a label.
     */
    public static final Pattern ID_PATTERN = Pattern.compile("[a-z0-9-]{2,50}");

    private AppLauncherModel()
    {
        // Constants only.
    }

    /**
     * @param reference a document reference
     * @param spaces the names of the spaces, from the root
     * @return {@code true} if the document is directly in the given space
     */
    public static boolean isInSpace(DocumentReference reference, List<String> spaces)
    {
        return getSpaceNames(reference).equals(spaces);
    }

    /**
     * @param reference a document reference
     * @param spaces the names of the spaces, from the root
     * @return {@code true} if the document is in the given space or in one of its sub-spaces
     */
    public static boolean isUnderSpace(DocumentReference reference, List<String> spaces)
    {
        List<String> names = getSpaceNames(reference);
        return names.size() >= spaces.size() && names.subList(0, spaces.size()).equals(spaces);
    }

    private static List<String> getSpaceNames(DocumentReference reference)
    {
        return reference.getSpaceReferences().stream().map(EntityReference::getName).toList();
    }
}
