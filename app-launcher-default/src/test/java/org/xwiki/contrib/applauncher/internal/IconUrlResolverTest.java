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

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.RegisterExtension;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;
import org.xwiki.model.reference.DocumentReference;
import org.xwiki.model.reference.WikiReference;
import org.xwiki.test.LogLevel;
import org.xwiki.test.junit5.LogCaptureExtension;
import org.xwiki.test.junit5.mockito.InjectMockComponents;

import com.xpn.xwiki.XWikiContext;
import com.xpn.xwiki.XWikiException;
import com.xpn.xwiki.doc.XWikiAttachment;
import com.xpn.xwiki.doc.XWikiDocument;
import com.xpn.xwiki.test.MockitoOldcore;
import com.xpn.xwiki.test.junit5.mockito.InjectMockitoOldcore;
import com.xpn.xwiki.test.junit5.mockito.OldcoreTest;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/**
 * Unit tests for {@link IconUrlResolver}.
 *
 * @version $Id$
 */
@OldcoreTest
class IconUrlResolverTest
{
    private static final DocumentReference MEDIA =
        new DocumentReference(AppLauncherModel.MEDIA_DOCUMENT, new WikiReference("subwiki"));

    private static final String CI_URL = "/xwiki/wiki/subwiki/download/AppLauncher/Media/WebHome/ci.png";

    @InjectMockitoOldcore
    private MockitoOldcore oldcore;

    @InjectMockComponents
    private IconUrlResolver resolver;

    @RegisterExtension
    private LogCaptureExtension logCapture = new LogCaptureExtension(LogLevel.WARN);

    private final XWikiDocument mediaDocument = mock(XWikiDocument.class);

    @BeforeEach
    void setUp() throws Exception
    {
        doReturn(this.mediaDocument).when(this.oldcore.getSpyXWiki()).getDocument(eq(MEDIA), any(XWikiContext.class));
        when(this.mediaDocument.getAttachment("ci.png")).thenReturn(mock(XWikiAttachment.class));
        when(this.mediaDocument.getAttachmentURL(eq("ci.png"), eq("download"), any(XWikiContext.class)))
            .thenReturn(CI_URL);
    }

    @Test
    void resolvesExistingLogo()
    {
        assertEquals(Optional.of(CI_URL), this.resolver.resolve("subwiki", "ci.png"));
    }

    @Test
    void missingAttachment()
    {
        assertEquals(Optional.empty(), this.resolver.resolve("subwiki", "git.png"));
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = { " " })
    void noLogo(String fileName)
    {
        assertEquals(Optional.empty(), this.resolver.resolve("subwiki", fileName));
    }

    @Test
    void failureToLoadMediaPage() throws Exception
    {
        doThrow(new XWikiException(0, 0, "Store error")).when(this.oldcore.getSpyXWiki()).getDocument(eq(MEDIA),
            any(XWikiContext.class));

        assertEquals(Optional.empty(), this.resolver.resolve("subwiki", "ci.png"));
        assertEquals("Failed to compute the URL of the App Launcher logo [ci.png]. Root cause: [Error number 0 in 0: "
            + "Store error]", this.logCapture.getMessage(0));
    }
}
