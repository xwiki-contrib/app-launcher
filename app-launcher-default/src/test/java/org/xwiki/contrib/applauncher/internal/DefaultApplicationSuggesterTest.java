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

import java.util.Arrays;
import java.util.Collection;
import java.util.List;
import java.util.Set;
import java.util.concurrent.atomic.AtomicLong;

import javax.inject.Named;
import javax.inject.Provider;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.RegisterExtension;
import org.mockito.ArgumentCaptor;
import org.xwiki.contrib.applauncher.AppLauncherException;
import org.xwiki.contrib.applauncher.AppLauncherException.Reason;
import org.xwiki.contrib.applauncher.ApplicationSuggestion;
import org.xwiki.contrib.applauncher.Category;
import org.xwiki.contrib.applauncher.ShortcutCatalog;
import org.xwiki.localization.ContextualLocalizationManager;
import org.xwiki.model.reference.DocumentReference;
import org.xwiki.model.reference.DocumentReferenceResolver;
import org.xwiki.model.reference.EntityReferenceSerializer;
import org.xwiki.observation.ObservationManager;
import org.xwiki.test.LogLevel;
import org.xwiki.test.junit5.LogCaptureExtension;
import org.xwiki.test.junit5.mockito.ComponentTest;
import org.xwiki.test.junit5.mockito.InjectMockComponents;
import org.xwiki.test.junit5.mockito.MockComponent;

import com.xpn.xwiki.XWiki;
import com.xpn.xwiki.XWikiContext;
import com.xpn.xwiki.XWikiException;
import com.xpn.xwiki.doc.XWikiDocument;
import com.xpn.xwiki.user.api.XWikiGroupService;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * Unit tests for {@link DefaultApplicationSuggester}.
 *
 * @version $Id$
 */
@ComponentTest
class DefaultApplicationSuggesterTest
{
    private static final DocumentReference ALICE = new DocumentReference("xwiki", "XWiki", "Alice");

    private static final DocumentReference ADMIN = new DocumentReference("xwiki", "XWiki", "Admin");

    private static final DocumentReference ROOT = new DocumentReference("xwiki", "XWiki", "Root");

    private static final String GROUP = "XWiki.XWikiAdminGroup";

    private static final String NOTIFY_FAILURE = "Failed to notify the administrators";

    private static final ApplicationSuggestion VALID = new ApplicationSuggestion(" CI ", "https://ci.example.org",
        "Builds", "dev", "Useful\u0007");

    @InjectMockComponents
    private DefaultApplicationSuggester suggester;

    @MockComponent
    private Provider<XWikiContext> contextProvider;

    @MockComponent
    private ShortcutCatalog catalog;

    @MockComponent
    private ObservationManager observation;

    @MockComponent
    private SuggestionMailer mailer;

    @MockComponent
    private ContextualLocalizationManager localization;

    @MockComponent
    @Named("current")
    private DocumentReferenceResolver<String> resolver;

    @MockComponent
    private EntityReferenceSerializer<String> serializer;

    @RegisterExtension
    private LogCaptureExtension logCapture = new LogCaptureExtension(LogLevel.WARN);

    private final XWikiContext xcontext = mock(XWikiContext.class);

    private final XWiki wiki = mock(XWiki.class);

    private final XWikiGroupService groupService = mock(XWikiGroupService.class);

    private final XWikiDocument adminProfile = mock(XWikiDocument.class);

    private final XWikiDocument rootProfile = mock(XWikiDocument.class);

    @BeforeEach
    void setUp() throws Exception
    {
        when(this.contextProvider.get()).thenReturn(this.xcontext);
        when(this.xcontext.getUserReference()).thenReturn(ALICE);
        when(this.xcontext.getWikiId()).thenReturn("xwiki");
        when(this.xcontext.getWiki()).thenReturn(this.wiki);
        when(this.wiki.getGroupService(this.xcontext)).thenReturn(this.groupService);
        when(this.groupService.getAllMembersNamesForGroup(GROUP, 100, 0, this.xcontext))
            .thenReturn(List.of("XWiki.Admin", "XWiki.Root"));
        when(this.resolver.resolve("XWiki.Admin")).thenReturn(ADMIN);
        when(this.resolver.resolve("XWiki.Root")).thenReturn(ROOT);
        when(this.serializer.serialize(any(DocumentReference.class))).thenAnswer(
            invocation -> invocation.<DocumentReference>getArgument(0).toString());
        when(this.wiki.getDocument(ADMIN, this.xcontext)).thenReturn(this.adminProfile);
        when(this.wiki.getDocument(ROOT, this.xcontext)).thenReturn(this.rootProfile);
        when(this.adminProfile.getStringValue("XWiki.XWikiUsers", "email")).thenReturn("admin@example.org");
        when(this.rootProfile.getStringValue("XWiki.XWikiUsers", "email")).thenReturn("");
        when(this.mailer.send(any(), anyString(), anyString())).thenReturn(true);
        when(this.catalog.getCategories(false)).thenReturn(List.of(new Category("dev", "Development", 1, false)));
        // A translation is shown as its key followed by its parameters.
        when(this.localization.getTranslationPlain(anyString(), any(Object[].class))).thenAnswer(
            invocation -> invocation.getArgument(0) + Arrays.toString(
                Arrays.copyOfRange(invocation.getArguments(), 1, invocation.getArguments().length)));
    }

    private String message(ApplicationSuggestion suggestion, Reason reason)
    {
        AppLauncherException e = assertThrows(AppLauncherException.class, () -> this.suggester.suggest(suggestion));
        assertEquals(reason, e.getReason());
        return e.getMessage();
    }

    @Test
    void guestCannotSuggest()
    {
        when(this.xcontext.getUserReference()).thenReturn(null);

        message(VALID, Reason.FORBIDDEN);

        verify(this.observation, never()).notify(any(), any(), any());
    }

    @Test
    void suggestionNotifiesAndMailsTheAdministrators() throws Exception
    {
        this.suggester.suggest(VALID);

        ArgumentCaptor<ApplicationSuggestedEvent> event = ArgumentCaptor.forClass(ApplicationSuggestedEvent.class);
        ArgumentCaptor<String> body = ArgumentCaptor.forClass(String.class);
        verify(this.observation).notify(event.capture(), eq("AppLauncher"), body.capture());
        assertEquals(Set.of(ADMIN.toString(), ROOT.toString()), event.getValue().getTarget());
        assertEquals("{\"name\":\"CI\",\"url\":\"https://ci.example.org\",\"description\":\"Builds\","
            + "\"comment\":\"Useful\",\"category\":\"Development\"}", body.getValue());

        // Only the administrator who has an address is written to.
        verify(this.mailer).send(eq(List.of("admin@example.org")),
            eq("applauncher.suggestion.mail.subject[CI]"),
            eq("applauncher.suggestion.mail.body[" + ALICE + ", CI, https://ci.example.org, Builds, Development, "
                + "Useful]"));
    }

    @Test
    void nameCannotAddMailHeaders() throws Exception
    {
        this.suggester.suggest(new ApplicationSuggestion("CI\r\nBcc: spy@example.org", "https://ci.example.org", "",
            "", ""));

        ArgumentCaptor<String> subject = ArgumentCaptor.forClass(String.class);
        verify(this.mailer).send(any(Collection.class), subject.capture(), anyString());
        assertFalse(subject.getValue().contains("\n"));
        assertTrue(subject.getValue().contains("Bcc: spy@example.org"));
    }

    @Test
    void suggestionWithoutOptionalFields() throws Exception
    {
        this.suggester.suggest(new ApplicationSuggestion("CI", "https://ci.example.org", null, null, null));

        verify(this.observation).notify(any(ApplicationSuggestedEvent.class), eq("AppLauncher"), eq(
            "{\"name\":\"CI\",\"url\":\"https://ci.example.org\",\"description\":\"\",\"comment\":\"\","
                + "\"category\":\"\"}"));
    }

    @Test
    void invalidSuggestionListsEveryError()
    {
        String longText = "x".repeat(501);
        String message = message(new ApplicationSuggestion(" ", "ftp://ci.example.org", longText, "unknown", longText),
            Reason.INVALID);

        assertTrue(message.contains("applauncher.suggestion.name.length[60]"), message);
        assertTrue(message.contains("applauncher.validation.shortcut.url.invalid"), message);
        assertTrue(message.contains("applauncher.suggestion.description.length[200]"), message);
        assertTrue(message.contains("applauncher.suggestion.comment.length[500]"), message);
        assertTrue(message.contains("applauncher.suggestion.category.unknown[unknown]"), message);
        verify(this.observation, never()).notify(any(), any(), any());
    }

    @Test
    void tooManySuggestions() throws Exception
    {
        AtomicLong now = new AtomicLong();
        this.suggester.setLimiter(new SuggestionRateLimiter(1, 100, now::get));
        this.suggester.suggest(VALID);

        assertEquals("applauncher.suggestion.tooMany[5]", message(VALID, Reason.INVALID));
    }

    @Test
    void groupWithoutMember() throws Exception
    {
        when(this.groupService.getAllMembersNamesForGroup(GROUP, 100, 0, this.xcontext)).thenReturn(List.of());

        assertEquals("applauncher.suggestion.noAdministrator[]", message(VALID, Reason.ERROR));
    }

    @Test
    void membersAreReadPageByPage() throws Exception
    {
        List<String> first = new java.util.ArrayList<>();
        for (int i = 0; i < 100; i++) {
            first.add("XWiki.Admin");
        }
        when(this.groupService.getAllMembersNamesForGroup(GROUP, 100, 0, this.xcontext)).thenReturn(first);
        when(this.groupService.getAllMembersNamesForGroup(GROUP, 100, 100, this.xcontext))
            .thenReturn(List.of("XWiki.Root"));

        this.suggester.suggest(VALID);

        verify(this.groupService).getAllMembersNamesForGroup(GROUP, 100, 100, this.xcontext);
        verify(this.mailer).send(eq(List.of("admin@example.org")), anyString(), anyString());
    }

    @Test
    void groupCannotBeRead() throws Exception
    {
        when(this.groupService.getAllMembersNamesForGroup(GROUP, 100, 0, this.xcontext))
            .thenThrow(new XWikiException());

        message(VALID, Reason.ERROR);
    }

    @Test
    void failedNotificationStillSendsTheMails() throws Exception
    {
        doThrow(new IllegalStateException("No listener")).when(this.observation).notify(any(), any(), any());

        this.suggester.suggest(VALID);

        verify(this.mailer).send(any(), anyString(), anyString());
        assertTrue(this.logCapture.getMessage(0).startsWith(NOTIFY_FAILURE));
    }

    @Test
    void failedMailsStillNotify() throws Exception
    {
        when(this.mailer.send(any(), anyString(), anyString())).thenReturn(false);

        this.suggester.suggest(VALID);

        verify(this.observation).notify(any(), any(), any());
    }

    @Test
    void nothingSentIsAnError()
    {
        when(this.mailer.send(any(), anyString(), anyString())).thenReturn(false);
        doThrow(new IllegalStateException("No listener")).when(this.observation).notify(any(), any(), any());

        assertEquals("applauncher.suggestion.failed[]", message(VALID, Reason.ERROR));
        assertTrue(this.logCapture.getMessage(0).startsWith(NOTIFY_FAILURE));
    }

    @Test
    void unreadableProfileHasNoAddress() throws Exception
    {
        when(this.wiki.getDocument(ADMIN, this.xcontext)).thenThrow(new XWikiException());

        this.suggester.suggest(VALID);

        verify(this.mailer).send(eq(List.of()), anyString(), anyString());
        verify(this.observation).notify(any(), any(), any());
        assertTrue(this.logCapture.getMessage(0).startsWith("Failed to read the e-mail address of"));
    }
}
