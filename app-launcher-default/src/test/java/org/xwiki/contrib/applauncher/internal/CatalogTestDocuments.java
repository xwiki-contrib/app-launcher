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

import org.xwiki.model.reference.DocumentReference;

import com.xpn.xwiki.doc.XWikiDocument;
import com.xpn.xwiki.objects.BaseObject;

/**
 * Builds in-memory catalog pages for tests.
 *
 * @version $Id$
 */
final class CatalogTestDocuments
{
    static final String WIKI = "xwiki";

    private CatalogTestDocuments()
    {
    }

    static XWikiDocument shortcutDocument(String wiki, String id, String name, String categoryId, String url)
    {
        XWikiDocument document =
            new XWikiDocument(new DocumentReference(wiki, AppLauncherModel.SHORTCUTS_SPACE, id));
        BaseObject object = newObject(AppLauncherModel.SHORTCUT_CLASS);
        object.setStringValue(AppLauncherModel.SHORTCUT_NAME, name);
        object.setStringValue(AppLauncherModel.SHORTCUT_CATEGORY, categoryId);
        object.setStringValue(AppLauncherModel.SHORTCUT_URL, url);
        document.addXObject(object);
        return document;
    }

    static XWikiDocument categoryDocument(String wiki, String id, String label, int order, boolean archived)
    {
        XWikiDocument document =
            new XWikiDocument(new DocumentReference(wiki, AppLauncherModel.CATEGORIES_SPACE, id));
        BaseObject object = newObject(AppLauncherModel.CATEGORY_CLASS);
        object.setStringValue(AppLauncherModel.CATEGORY_LABEL, label);
        object.setIntValue(AppLauncherModel.CATEGORY_ORDER, order);
        object.setIntValue(AppLauncherModel.ARCHIVED, archived ? 1 : 0);
        document.addXObject(object);
        return document;
    }

    static XWikiDocument labelDocument(String wiki, String id, String text, boolean archived)
    {
        XWikiDocument document = new XWikiDocument(new DocumentReference(wiki, AppLauncherModel.LABELS_SPACE, id));
        BaseObject object = newObject(AppLauncherModel.LABEL_CLASS);
        object.setStringValue(AppLauncherModel.LABEL_TEXT, text);
        object.setIntValue(AppLauncherModel.ARCHIVED, archived ? 1 : 0);
        document.addXObject(object);
        return document;
    }

    static BaseObject newObject(org.xwiki.model.reference.EntityReference classReference)
    {
        BaseObject object = new BaseObject();
        object.setXClassReference(classReference);
        return object;
    }
}
