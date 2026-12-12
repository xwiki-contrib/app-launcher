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
package org.xwiki.contrib.applauncher.script;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import javax.inject.Provider;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.RegisterExtension;
import org.mockito.ArgumentCaptor;
import org.xwiki.container.Container;
import org.xwiki.container.Request;
import org.xwiki.container.servlet.ServletRequest;
import org.xwiki.contrib.applauncher.internal.AdministrationResult;
import org.xwiki.contrib.applauncher.internal.AppLauncherModel;
import org.xwiki.contrib.applauncher.internal.CatalogAdministration;
import org.xwiki.contrib.applauncher.internal.CatalogEntryType;
import org.xwiki.contrib.applauncher.internal.CatalogError;
import org.xwiki.contrib.applauncher.internal.CatalogValidator;
import org.xwiki.contrib.applauncher.internal.CategoryInput;
import org.xwiki.contrib.applauncher.internal.LabelInput;
import org.xwiki.contrib.applauncher.internal.LogoInput;
import org.xwiki.contrib.applauncher.internal.ShortcutInput;
import org.xwiki.csrf.CSRFToken;
import org.xwiki.script.service.ScriptService;
import org.xwiki.security.authorization.AccessDeniedException;
import org.xwiki.test.LogLevel;
import org.xwiki.test.junit5.LogCaptureExtension;
import org.xwiki.test.junit5.mockito.ComponentTest;
import org.xwiki.test.junit5.mockito.InjectMockComponents;
import org.xwiki.test.junit5.mockito.MockComponent;

import com.xpn.xwiki.XWiki;
import com.xpn.xwiki.XWikiContext;
import com.xpn.xwiki.XWikiException;
import com.xpn.xwiki.plugin.fileupload.FileUploadPlugin;

import jakarta.servlet.http.HttpServletRequest;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyBoolean;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * Unit tests for {@link AdministrationScriptService}.
 *
 * @version $Id$
 */
@ComponentTest
class AdministrationScriptServiceTest
{
    private static final String TOKEN = "token";

    @InjectMockComponents(role = ScriptService.class)
    private AdministrationScriptService service;

    @MockComponent
    private Provider<XWikiContext> contextProvider;

    @MockComponent
    private Container container;

    @MockComponent
    private CatalogAdministration administration;

    @MockComponent
    private CatalogValidator validator;

    @MockComponent
    private CSRFToken csrfToken;

    @RegisterExtension
    private LogCaptureExtension logCapture = new LogCaptureExtension(LogLevel.WARN);

    private final XWikiContext xcontext = mock(XWikiContext.class);

    private final FileUploadPlugin upload = mock(FileUploadPlugin.class);

    private final ServletRequest request = mock(ServletRequest.class);

    private final HttpServletRequest httpRequest = mock(HttpServletRequest.class);

    @BeforeEach
    void setUp()
    {
        when(this.contextProvider.get()).thenReturn(this.xcontext);
        XWiki xwiki = mock(XWiki.class);
        when(this.xcontext.getWiki()).thenReturn(xwiki);
        when(xwiki.getPlugin("fileupload", this.xcontext)).thenReturn(this.upload);
        when(this.container.getRequest()).thenReturn(this.request);
        when(this.request.getRequest()).thenReturn(this.httpRequest);
        when(this.httpRequest.getMethod()).thenReturn("POST");
        when(this.csrfToken.isTokenValid(TOKEN)).thenReturn(true);
        when(this.validator.getMessage(any())).thenAnswer(invocation -> "message: "
            + ((CatalogError) invocation.getArgument(0)).translationKey());
    }

    @Test
    void hasAccess()
    {
        when(this.administration.hasAccess()).thenReturn(true);

        assertTrue(this.service.hasAccess());
    }

    // Shortcuts

    @Test
    void saveShortcut() throws Exception
    {
        mockShortcutFields(TOKEN);
        when(this.upload.getFileName("logo", this.xcontext)).thenReturn("ci.png");
        when(this.upload.getFileItemInputStream("logo", this.xcontext))
            .thenReturn(new ByteArrayInputStream(new byte[] { 1, 2 }));
        when(this.administration.saveShortcut(any(), eq(true), any(), eq(true)))
            .thenReturn(AdministrationResult.SUCCESS);

        Map<String, Object> result = this.service.saveShortcut(true);

        assertEquals(true, result.get("success"));
        assertEquals(List.of(), result.get("errors"));
        assertEquals("CI", ((Map<?, ?>) result.get("values")).get("name"));
        assertEquals("beta", ((Map<?, ?>) result.get("values")).get("label"));
        @SuppressWarnings("unchecked")
        ArgumentCaptor<Optional<LogoInput>> logo = ArgumentCaptor.forClass(Optional.class);
        verify(this.administration).saveShortcut(eq(new ShortcutInput("ci", "CI", "Continuous integration", "dev",
            "https://ci.example.org", true, false, true, "beta")), eq(true), logo.capture(), eq(true));
        assertEquals("ci.png", logo.getValue().orElseThrow().fileName());
        assertArrayEquals(new byte[] { 1, 2 }, logo.getValue().orElseThrow().content());
    }

    @Test
    void saveShortcutWithoutLogo() throws Exception
    {
        mockShortcutFields(TOKEN);
        CatalogError error = CatalogError.of("applauncher.validation.shortcut.url.missing");
        when(this.administration.saveShortcut(any(), eq(false), eq(Optional.empty()), eq(true)))
            .thenReturn(AdministrationResult.failure(error));

        Map<String, Object> result = this.service.saveShortcut(false);

        assertEquals(false, result.get("success"));
        assertEquals(List.of("message: applauncher.validation.shortcut.url.missing"), result.get("errors"));
    }

    @Test
    void saveShortcutRequiresPostAndToken() throws Exception
    {
        when(this.httpRequest.getMethod()).thenReturn("GET");
        assertEquals(List.of("message: applauncher.administration.error.method"),
            this.service.saveShortcut(true).get("errors"));

        when(this.httpRequest.getMethod()).thenReturn("POST");
        mockShortcutFields("invalid");
        Map<String, Object> result = this.service.saveShortcut(true);
        assertEquals(List.of("message: applauncher.administration.error.csrf"), result.get("errors"));
        assertEquals("ci", ((Map<?, ?>) result.get("values")).get("id"));

        verify(this.administration, never()).saveShortcut(any(), anyBoolean(), any(), anyBoolean());
    }

    @Test
    void saveShortcutOutsideServletRequest()
    {
        when(this.container.getRequest()).thenReturn(mock(Request.class));

        assertEquals(List.of("message: applauncher.administration.error.method"),
            this.service.saveShortcut(true).get("errors"));
    }

    @Test
    void saveShortcutErrors() throws Exception
    {
        mockShortcutFields(TOKEN);
        when(this.administration.saveShortcut(any(), anyBoolean(), any(), anyBoolean()))
            .thenThrow(AccessDeniedException.class);
        assertEquals(List.of("message: applauncher.administration.error.forbidden"),
            this.service.saveShortcut(true).get("errors"));

        when(this.upload.getFileName("logo", this.xcontext)).thenReturn("ci.png");
        when(this.upload.getFileItemInputStream("logo", this.xcontext)).thenThrow(new IOException("Disk error"));
        Map<String, Object> result = this.service.saveShortcut(true);
        assertEquals(List.of("message: applauncher.administration.error.save"), result.get("errors"));
        assertEquals("CI", ((Map<?, ?>) result.get("values")).get("name"));
        assertEquals("Failed to save the App Launcher shortcut.", this.logCapture.getMessage(0));
    }

    // Categories

    @Test
    void saveCategory() throws Exception
    {
        mockCategoryParameters(TOKEN);
        when(this.administration.saveCategory(new CategoryInput("dev", "Development", 3, true), true))
            .thenReturn(AdministrationResult.SUCCESS);

        Map<String, Object> result = this.service.saveCategory(true);

        assertEquals(true, result.get("success"));
        assertEquals(Map.of("id", "dev", "label", "Development", "order", 3, "archived", true), result.get("values"));
    }

    @Test
    void saveCategoryRequiresPostAndToken() throws Exception
    {
        mockCategoryParameters("invalid");
        assertEquals(List.of("message: applauncher.administration.error.csrf"),
            this.service.saveCategory(false).get("errors"));

        when(this.httpRequest.getMethod()).thenReturn("GET");
        assertEquals(List.of("message: applauncher.administration.error.method"),
            this.service.saveCategory(false).get("errors"));

        verify(this.administration, never()).saveCategory(any(), anyBoolean());
    }

    @Test
    void saveCategoryErrors() throws Exception
    {
        mockCategoryParameters(TOKEN);
        when(this.administration.saveCategory(any(), anyBoolean())).thenThrow(AccessDeniedException.class);
        assertEquals(List.of("message: applauncher.administration.error.forbidden"),
            this.service.saveCategory(true).get("errors"));

        doThrow(new XWikiException()).when(this.administration).saveCategory(any(), anyBoolean());
        assertEquals(List.of("message: applauncher.administration.error.save"),
            this.service.saveCategory(true).get("errors"));
        assertEquals("Failed to save the App Launcher category [dev].", this.logCapture.getMessage(0));
    }

    // Labels

    @Test
    void saveLabel() throws Exception
    {
        mockLabelParameters(TOKEN);
        when(this.administration.saveLabel(new LabelInput("beta", "Beta", true), true))
            .thenReturn(AdministrationResult.SUCCESS);

        Map<String, Object> result = this.service.saveLabel(true);

        assertEquals(true, result.get("success"));
        assertEquals(Map.of("id", "beta", "text", "Beta", "archived", true), result.get("values"));
    }

    @Test
    void saveLabelRequiresPostAndToken() throws Exception
    {
        mockLabelParameters("invalid");
        assertEquals(List.of("message: applauncher.administration.error.csrf"),
            this.service.saveLabel(false).get("errors"));

        when(this.httpRequest.getMethod()).thenReturn("GET");
        assertEquals(List.of("message: applauncher.administration.error.method"),
            this.service.saveLabel(false).get("errors"));

        verify(this.administration, never()).saveLabel(any(), anyBoolean());
    }

    @Test
    void saveLabelErrors() throws Exception
    {
        mockLabelParameters(TOKEN);
        when(this.administration.saveLabel(any(), anyBoolean())).thenThrow(AccessDeniedException.class);
        assertEquals(List.of("message: applauncher.administration.error.forbidden"),
            this.service.saveLabel(true).get("errors"));

        doThrow(new XWikiException()).when(this.administration).saveLabel(any(), anyBoolean());
        assertEquals(List.of("message: applauncher.administration.error.save"),
            this.service.saveLabel(true).get("errors"));
        assertEquals("Failed to save the App Launcher label [beta].", this.logCapture.getMessage(0));
    }

    // Actions

    @Test
    void proposeId() throws Exception
    {
        mockActionParameters("proposeId", "shortcut", null);
        when(this.request.getParameter("name")).thenReturn("Git Lab");
        when(this.httpRequest.getMethod()).thenReturn("GET");
        when(this.administration.proposeId(CatalogEntryType.SHORTCUT, "Git Lab")).thenReturn("git-lab");

        Map<String, Object> result = this.service.handleAction();

        assertEquals(true, result.get("success"));
        assertEquals("git-lab", result.get("id"));
    }

    @Test
    void archiveRestoreAndDelete() throws Exception
    {
        when(this.administration.setArchived(any(), any(), anyBoolean())).thenReturn(AdministrationResult.SUCCESS);
        when(this.administration.delete(any(), any())).thenReturn(AdministrationResult.SUCCESS);

        mockActionParameters("archive", "category", TOKEN);
        assertEquals(true, this.service.handleAction().get("success"));
        verify(this.administration).setArchived(CatalogEntryType.CATEGORY, "entry", true);

        mockActionParameters("restore", "shortcut", TOKEN);
        assertEquals(true, this.service.handleAction().get("success"));
        verify(this.administration).setArchived(CatalogEntryType.SHORTCUT, "entry", false);

        mockActionParameters("delete", "shortcut", TOKEN);
        assertEquals(true, this.service.handleAction().get("success"));
        verify(this.administration).delete(CatalogEntryType.SHORTCUT, "entry");
    }

    @Test
    void invalidActions() throws Exception
    {
        mockActionParameters("archive", "unknown", TOKEN);
        assertEquals(List.of("message: applauncher.administration.error.request"),
            this.service.handleAction().get("errors"));

        mockActionParameters("rename", "shortcut", TOKEN);
        assertEquals(List.of("message: applauncher.administration.error.request"),
            this.service.handleAction().get("errors"));

        mockActionParameters("delete", "shortcut", "invalid");
        assertEquals(List.of("message: applauncher.administration.error.csrf"),
            this.service.handleAction().get("errors"));

        mockActionParameters("delete", "shortcut", TOKEN);
        when(this.httpRequest.getMethod()).thenReturn("GET");
        assertEquals(List.of("message: applauncher.administration.error.method"),
            this.service.handleAction().get("errors"));

        verify(this.administration, never()).delete(any(), any());
    }

    @Test
    void actionErrors() throws Exception
    {
        mockActionParameters("delete", "shortcut", TOKEN);
        when(this.administration.delete(any(), any())).thenThrow(AccessDeniedException.class);
        assertEquals(List.of("message: applauncher.administration.error.forbidden"),
            this.service.handleAction().get("errors"));

        mockActionParameters("archive", "shortcut", TOKEN);
        when(this.administration.setArchived(any(), any(), anyBoolean())).thenThrow(new XWikiException());
        assertEquals(List.of("message: applauncher.administration.error.save"),
            this.service.handleAction().get("errors"));
        assertEquals("Failed to perform the App Launcher action [archive].", this.logCapture.getMessage(0));
    }

    @Test
    void actionWithoutRequest()
    {
        when(this.container.getRequest()).thenReturn(null);

        assertEquals(List.of("message: applauncher.administration.error.request"),
            this.service.handleAction().get("errors"));
    }

    private void mockShortcutFields(String token) throws XWikiException
    {
        when(this.upload.getFileItemAsString("id", this.xcontext)).thenReturn("ci");
        when(this.upload.getFileItemAsString("name", this.xcontext)).thenReturn("CI");
        when(this.upload.getFileItemAsString("description", this.xcontext)).thenReturn("Continuous integration");
        when(this.upload.getFileItemAsString("category", this.xcontext)).thenReturn("dev");
        when(this.upload.getFileItemAsString("url", this.xcontext)).thenReturn("https://ci.example.org");
        when(this.upload.getFileItemAsString("byDefault", this.xcontext)).thenReturn("true");
        when(this.upload.getFileItemAsString("recommended", this.xcontext)).thenReturn("true");
        when(this.upload.getFileItemAsString("label", this.xcontext)).thenReturn("beta");
        when(this.upload.getFileItemAsString("removeLogo", this.xcontext)).thenReturn("true");
        when(this.upload.getFileItemAsString("form_token", this.xcontext)).thenReturn(token);
    }

    private void mockCategoryParameters(String token)
    {
        when(this.request.getParameter("id")).thenReturn("dev");
        when(this.request.getParameter("label")).thenReturn("Development");
        when(this.request.getParameter("order")).thenReturn(" 3 ");
        when(this.request.getParameter("archived")).thenReturn("true");
        when(this.request.getParameter("form_token")).thenReturn(token);
    }

    private void mockLabelParameters(String token)
    {
        when(this.request.getParameter("id")).thenReturn("beta");
        when(this.request.getParameter("text")).thenReturn("Beta");
        when(this.request.getParameter("archived")).thenReturn("true");
        when(this.request.getParameter("form_token")).thenReturn(token);
    }

    private void mockActionParameters(String action, String type, String token)
    {
        when(this.request.getParameter("action")).thenReturn(action);
        when(this.request.getParameter("type")).thenReturn(type);
        when(this.request.getParameter("id")).thenReturn("entry");
        when(this.request.getParameter("form_token")).thenReturn(token);
    }

    // Settings

    @Test
    void saveSettings() throws Exception
    {
        when(this.request.getParameter("newDuration")).thenReturn(" 30 ");
        when(this.request.getParameter("form_token")).thenReturn(TOKEN);
        when(this.administration.saveSettings(30)).thenReturn(AdministrationResult.SUCCESS);

        Map<String, Object> result = this.service.saveSettings();

        assertEquals(true, result.get("success"));
        assertEquals(Map.of("newDuration", "30"), result.get("values"));
    }

    @Test
    void saveSettingsRequiresPostAndToken() throws Exception
    {
        when(this.request.getParameter("newDuration")).thenReturn("30");
        when(this.request.getParameter("form_token")).thenReturn("invalid");
        assertEquals(List.of("message: applauncher.administration.error.csrf"),
            this.service.saveSettings().get("errors"));

        when(this.httpRequest.getMethod()).thenReturn("GET");
        assertEquals(List.of("message: applauncher.administration.error.method"),
            this.service.saveSettings().get("errors"));

        verify(this.administration, never()).saveSettings(anyInt());
    }

    @Test
    void saveSettingsRejectsNonNumericDuration() throws Exception
    {
        when(this.request.getParameter("form_token")).thenReturn(TOKEN);
        for (String duration : new String[] { null, "", "abc", "-1", "1.5", "12345" }) {
            when(this.request.getParameter("newDuration")).thenReturn(duration);
            assertEquals(List.of("message: applauncher.administration.error.request"),
                this.service.saveSettings().get("errors"));
        }

        verify(this.administration, never()).saveSettings(anyInt());
    }

    @Test
    void saveSettingsErrors() throws Exception
    {
        when(this.request.getParameter("newDuration")).thenReturn("30");
        when(this.request.getParameter("form_token")).thenReturn(TOKEN);
        when(this.administration.saveSettings(30)).thenThrow(AccessDeniedException.class);
        assertEquals(List.of("message: applauncher.administration.error.forbidden"),
            this.service.saveSettings().get("errors"));

        doThrow(new XWikiException()).when(this.administration).saveSettings(30);
        assertEquals(List.of("message: applauncher.administration.error.save"),
            this.service.saveSettings().get("errors"));
        assertEquals("Failed to save the App Launcher settings.", this.logCapture.getMessage(0));
    }

    @Test
    void getNewDuration() throws Exception
    {
        when(this.administration.getNewDuration()).thenReturn(21);
        assertEquals(21, this.service.getNewDuration());

        when(this.administration.getNewDuration()).thenThrow(AccessDeniedException.class);
        assertEquals(AppLauncherModel.DEFAULT_NEW_DURATION, this.service.getNewDuration());
    }
}
