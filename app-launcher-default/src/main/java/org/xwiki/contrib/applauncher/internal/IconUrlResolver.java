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

import java.util.Optional;

import javax.inject.Inject;
import javax.inject.Provider;
import javax.inject.Singleton;

import org.apache.commons.lang3.StringUtils;
import org.slf4j.Logger;
import org.xwiki.component.annotation.Component;
import org.xwiki.model.reference.DocumentReference;
import org.xwiki.model.reference.WikiReference;

import com.xpn.xwiki.XWikiContext;
import com.xpn.xwiki.XWikiException;
import com.xpn.xwiki.doc.XWikiDocument;

/**
 * Computes the address of a shortcut logo, stored as an attachment of the media page ({@code AppLauncher.Media}),
 * which is readable by everyone.
 *
 * @version $Id$
 * @since 1.0.0
 */
@Component(roles = IconUrlResolver.class)
@Singleton
public class IconUrlResolver
{
    private static final String DOWNLOAD_ACTION = "download";

    @Inject
    private Provider<XWikiContext> contextProvider;

    @Inject
    private Logger logger;

    /**
     * @param wikiId the wiki of the catalog
     * @param fileName the file name of the logo in the media page, possibly empty
     * @return the address of the logo, or an empty optional if no logo is set or the attachment doesn't exist
     */
    public Optional<String> resolve(String wikiId, String fileName)
    {
        if (StringUtils.isBlank(fileName)) {
            return Optional.empty();
        }
        XWikiContext xcontext = this.contextProvider.get();
        DocumentReference mediaReference =
            new DocumentReference(AppLauncherModel.MEDIA_DOCUMENT, new WikiReference(wikiId));
        try {
            XWikiDocument mediaDocument = xcontext.getWiki().getDocument(mediaReference, xcontext);
            if (mediaDocument.getAttachment(fileName) == null) {
                this.logger.debug("The App Launcher logo [{}] doesn't exist in [{}].", fileName, mediaReference);
                return Optional.empty();
            }
            return Optional.of(mediaDocument.getAttachmentURL(fileName, DOWNLOAD_ACTION, xcontext));
        } catch (XWikiException e) {
            this.logger.warn("Failed to compute the URL of the App Launcher logo [{}]. Root cause: [{}]", fileName,
                e.getMessage());
            return Optional.empty();
        }
    }
}
