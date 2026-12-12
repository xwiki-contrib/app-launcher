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
import java.util.List;
import java.util.Optional;
import java.util.Date;

import javax.inject.Named;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.xwiki.contrib.applauncher.Category;
import org.xwiki.contrib.applauncher.Label;
import org.xwiki.model.reference.DocumentReference;
import org.xwiki.model.reference.WikiReference;
import org.xwiki.security.authorization.AccessDeniedException;
import org.xwiki.security.authorization.ContextualAuthorizationManager;
import org.xwiki.security.authorization.Right;
import org.xwiki.test.junit5.mockito.InjectMockComponents;
import org.xwiki.test.junit5.mockito.MockComponent;
import org.xwiki.user.UserReference;
import org.xwiki.user.UserReferenceResolver;

import com.xpn.xwiki.XWikiContext;
import com.xpn.xwiki.XWikiException;
import com.xpn.xwiki.doc.XWikiAttachment;
import com.xpn.xwiki.doc.XWikiDocument;
import com.xpn.xwiki.objects.BaseObject;
import com.xpn.xwiki.test.MockitoOldcore;
import com.xpn.xwiki.test.junit5.mockito.InjectMockitoOldcore;
import com.xpn.xwiki.test.junit5.mockito.OldcoreTest;
import com.xpn.xwiki.test.reference.ReferenceComponentList;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/**
 * Unit tests for {@link CatalogAdministration}.
 *
 * @version $Id$
 */
@OldcoreTest
@ReferenceComponentList
class CatalogAdministrationTest
{
    private static final String WIKI = CatalogTestDocuments.WIKI;

    private static final WikiReference WIKI_REFERENCE = new WikiReference(WIKI);

    private static final DocumentReference CI = new DocumentReference(WIKI, AppLauncherModel.SHORTCUTS_SPACE, "ci");

    private static final DocumentReference DEV = new DocumentReference(WIKI, AppLauncherModel.CATEGORIES_SPACE, "dev");

    private static final DocumentReference BETA = new DocumentReference(WIKI, AppLauncherModel.LABELS_SPACE, "beta");

    private static final DocumentReference MEDIA = new DocumentReference(AppLauncherModel.MEDIA_DOCUMENT,
        WIKI_REFERENCE);

    private static final byte[] PNG = { (byte) 0x89, 'P', 'N', 'G', '\r', '\n', 0x1A, '\n' };

    private static final ShortcutInput CI_INPUT =
        new ShortcutInput("ci", "CI", "Continuous integration", "dev", "https://ci.example.org", true, false, true);

    @InjectMockitoOldcore
    private MockitoOldcore oldcore;

    @InjectMockComponents
    private CatalogAdministration administration;

    @MockComponent
    private ContextualAuthorizationManager authorization;

    @MockComponent
    private CatalogValidator validator;

    @MockComponent
    private CatalogStore store;

    @MockComponent
    @Named("document")
    private UserReferenceResolver<DocumentReference> userReferenceResolver;

    private XWikiContext xcontext;

    @BeforeEach
    void setUp()
    {
        this.xcontext = this.oldcore.getXWikiContext();
        this.xcontext.setWikiId(WIKI);
        this.xcontext.setUserReference(new DocumentReference(WIKI, "XWiki", "Admin"));
        when(this.userReferenceResolver.resolve(any())).thenReturn(mock(UserReference.class));
        when(this.authorization.hasAccess(Right.ADMIN, WIKI_REFERENCE)).thenReturn(true);
        when(this.validator.validateSave(any())).thenReturn(List.of());
        when(this.validator.validateDeletion(any())).thenReturn(List.of());
        when(this.store.getCatalog(WIKI)).thenReturn(CatalogSnapshot.EMPTY);
    }

    @Test
    void hasAccess()
    {
        assertTrue(this.administration.hasAccess());
        when(this.authorization.hasAccess(Right.ADMIN, WIKI_REFERENCE)).thenReturn(false);
        assertFalse(this.administration.hasAccess());
    }

    @Test
    void operationsRequireAdministrationRight() throws Exception
    {
        doThrow(AccessDeniedException.class).when(this.authorization).checkAccess(Right.ADMIN, WIKI_REFERENCE);

        assertThrows(AccessDeniedException.class,
            () -> this.administration.saveShortcut(CI_INPUT, true, Optional.empty(), false));
        assertThrows(AccessDeniedException.class,
            () -> this.administration.saveCategory(new CategoryInput("dev", "Dev", 1, false), true));
        assertThrows(AccessDeniedException.class,
            () -> this.administration.saveLabel(new LabelInput("beta", "Beta", false), true));
        assertThrows(AccessDeniedException.class,
            () -> this.administration.setArchived(CatalogEntryType.SHORTCUT, "ci", true));
        assertThrows(AccessDeniedException.class,
            () -> this.administration.delete(CatalogEntryType.SHORTCUT, "ci"));
        assertThrows(AccessDeniedException.class,
            () -> this.administration.proposeId(CatalogEntryType.SHORTCUT, "CI"));
        assertTrue(getDocument(CI).isNew());
    }

    @Test
    void createShortcut() throws Exception
    {
        assertEquals(AdministrationResult.SUCCESS,
            this.administration.saveShortcut(CI_INPUT, true, Optional.empty(), false));

        XWikiDocument document = getDocument(CI);
        assertFalse(document.isNew());
        assertTrue(document.isHidden());
        assertEquals("CI", document.getTitle());
        assertEquals("AppLauncher: shortcut created", document.getComment());
        BaseObject shortcut = document.getXObject(AppLauncherModel.SHORTCUT_CLASS);
        assertEquals("CI", shortcut.getStringValue(AppLauncherModel.SHORTCUT_NAME));
        assertEquals("Continuous integration", shortcut.getLargeStringValue(AppLauncherModel.SHORTCUT_DESCRIPTION));
        assertEquals("dev", shortcut.getStringValue(AppLauncherModel.SHORTCUT_CATEGORY));
        assertEquals("https://ci.example.org", shortcut.getStringValue(AppLauncherModel.SHORTCUT_URL));
        assertEquals(1, shortcut.getIntValue(AppLauncherModel.SHORTCUT_BY_DEFAULT));
        assertEquals(1, shortcut.getIntValue(AppLauncherModel.SHORTCUT_RECOMMENDED));
        assertEquals("", shortcut.getStringValue(AppLauncherModel.SHORTCUT_LABEL));
        assertEquals(0, shortcut.getIntValue(AppLauncherModel.ARCHIVED));
    }

    @Test
    void createShortcutWithLabel() throws Exception
    {
        ShortcutInput input = new ShortcutInput("ci", "CI", "", "dev", "https://ci.example.org", false, false, false,
            "beta");

        assertEquals(AdministrationResult.SUCCESS,
            this.administration.saveShortcut(input, true, Optional.empty(), false));

        assertEquals("beta",
            getDocument(CI).getXObject(AppLauncherModel.SHORTCUT_CLASS).getStringValue(AppLauncherModel.SHORTCUT_LABEL));
    }

    @Test
    void createExistingShortcut() throws Exception
    {
        this.administration.saveShortcut(CI_INPUT, true, Optional.empty(), false);

        assertEquals(AdministrationResult.failure(CatalogError.of("applauncher.administration.shortcut.exists", "ci")),
            this.administration.saveShortcut(CI_INPUT, true, Optional.empty(), false));
    }

    @Test
    void createShortcutWithInvalidIdentifier() throws Exception
    {
        ShortcutInput input = new ShortcutInput("C I", "CI", "", "dev", "https://ci.example.org", false, false);

        assertEquals(AdministrationResult.failure(CatalogError.of("applauncher.validation.id.invalid", "C I")),
            this.administration.saveShortcut(input, true, Optional.empty(), false));
    }

    @Test
    void updateShortcut() throws Exception
    {
        this.administration.saveShortcut(CI_INPUT, true, Optional.empty(), false);
        ShortcutInput update = new ShortcutInput("ci", "CI server", "", "dev", "https://ci.example.org", false, true);

        assertEquals(AdministrationResult.SUCCESS,
            this.administration.saveShortcut(update, false, Optional.empty(), false));

        XWikiDocument document = getDocument(CI);
        assertEquals("CI server", document.getTitle());
        assertEquals("AppLauncher: shortcut updated", document.getComment());
        assertEquals(1, document.getXObject(AppLauncherModel.SHORTCUT_CLASS).getIntValue(AppLauncherModel.ARCHIVED));
    }

    @Test
    void updateMissingShortcut() throws Exception
    {
        assertEquals(
            AdministrationResult.failure(CatalogError.of("applauncher.administration.shortcut.notFound", "ci")),
            this.administration.saveShortcut(CI_INPUT, false, Optional.empty(), false));
    }

    @Test
    void invalidShortcutIsNotSaved() throws Exception
    {
        CatalogError error = CatalogError.of("applauncher.validation.shortcut.url.missing");
        when(this.validator.validateSave(any())).thenReturn(List.of(error));

        assertEquals(List.of(error),
            this.administration.saveShortcut(CI_INPUT, true, Optional.empty(), false).errors());
        assertTrue(getDocument(CI).isNew());
    }

    @Test
    void uploadLogo() throws Exception
    {
        XWikiDocument media = new XWikiDocument(MEDIA);
        XWikiAttachment oldLogo = new XWikiAttachment(media, "ci.jpg");
        oldLogo.setContent(new ByteArrayInputStream(new byte[] { 1 }));
        media.setAttachment(oldLogo);
        XWikiAttachment otherLogo = new XWikiAttachment(media, "ci-2.png");
        otherLogo.setContent(new ByteArrayInputStream(new byte[] { 1 }));
        media.setAttachment(otherLogo);
        this.oldcore.getSpyXWiki().saveDocument(media, this.xcontext);

        assertEquals(AdministrationResult.SUCCESS, this.administration.saveShortcut(CI_INPUT, true,
            Optional.of(new LogoInput("My Logo.PNG", PNG)), false));

        XWikiDocument savedMedia = getDocument(MEDIA);
        assertNotNull(savedMedia.getAttachment("ci.png"));
        assertNull(savedMedia.getAttachment("ci.jpg"));
        assertNotNull(savedMedia.getAttachment("ci-2.png"));
        assertTrue(savedMedia.isHidden());
        assertEquals("ci.png",
            getDocument(CI).getXObject(AppLauncherModel.SHORTCUT_CLASS).getStringValue(AppLauncherModel.SHORTCUT_ICON));
    }

    @Test
    void uploadLogoCreatesMediaPage() throws Exception
    {
        this.administration.saveShortcut(CI_INPUT, true, Optional.of(new LogoInput("ci.webp", PNG)), false);

        XWikiDocument media = getDocument(MEDIA);
        assertFalse(media.isNew());
        assertTrue(media.isHidden());
        assertEquals("App Launcher logos", media.getTitle());
        assertNotNull(media.getAttachment("ci.webp"));
    }

    @Test
    void uploadLogoWithForbiddenExtension() throws Exception
    {
        assertEquals(AdministrationResult.failure(CatalogError.of("applauncher.validation.logo.type", "ci.svg")),
            this.administration.saveShortcut(CI_INPUT, true, Optional.of(new LogoInput("ci.svg", PNG)), false));
        assertTrue(getDocument(CI).isNew());
        assertTrue(getDocument(MEDIA).isNew());
    }

    @Test
    void invalidLogoIsNotSaved() throws Exception
    {
        CatalogError error = CatalogError.of("applauncher.validation.logo.content", "ci.png");
        when(this.validator.validateSave(any())).thenAnswer(invocation -> {
            XWikiDocument document = invocation.getArgument(0);
            return document.getDocumentReference().equals(MEDIA) ? List.of(error) : List.of();
        });

        assertEquals(List.of(error), this.administration
            .saveShortcut(CI_INPUT, true, Optional.of(new LogoInput("ci.png", PNG)), false).errors());
        assertTrue(getDocument(CI).isNew());
        assertTrue(getDocument(MEDIA).isNew());
    }

    @Test
    void removeLogo() throws Exception
    {
        this.administration.saveShortcut(CI_INPUT, true, Optional.of(new LogoInput("ci.png", PNG)), false);

        this.administration.saveShortcut(CI_INPUT, false, Optional.empty(), true);

        assertNull(getDocument(MEDIA).getAttachment("ci.png"));
        assertEquals("",
            getDocument(CI).getXObject(AppLauncherModel.SHORTCUT_CLASS).getStringValue(AppLauncherModel.SHORTCUT_ICON));
    }

    @Test
    void removeMissingLogo() throws Exception
    {
        this.administration.saveShortcut(CI_INPUT, true, Optional.empty(), false);

        assertEquals(AdministrationResult.SUCCESS,
            this.administration.saveShortcut(CI_INPUT, false, Optional.empty(), true));
        assertTrue(getDocument(MEDIA).isNew());
    }

    @Test
    void createAndUpdateCategory() throws Exception
    {
        assertEquals(AdministrationResult.SUCCESS,
            this.administration.saveCategory(new CategoryInput("dev", "Development", 2, false), true));
        assertEquals(AdministrationResult.SUCCESS,
            this.administration.saveCategory(new CategoryInput("dev", "Dev tools", 3, true), false));

        XWikiDocument document = getDocument(DEV);
        assertTrue(document.isHidden());
        assertEquals("Dev tools", document.getTitle());
        assertEquals("AppLauncher: category updated", document.getComment());
        BaseObject category = document.getXObject(AppLauncherModel.CATEGORY_CLASS);
        assertEquals("Dev tools", category.getStringValue(AppLauncherModel.CATEGORY_LABEL));
        assertEquals(3, category.getIntValue(AppLauncherModel.CATEGORY_ORDER));
        assertEquals(1, category.getIntValue(AppLauncherModel.ARCHIVED));
    }

    @Test
    void categoryErrors() throws Exception
    {
        CategoryInput input = new CategoryInput("dev", "Development", 2, false);
        assertEquals(
            AdministrationResult.failure(CatalogError.of("applauncher.administration.category.notFound", "dev")),
            this.administration.saveCategory(input, false));

        CatalogError error = CatalogError.of("applauncher.validation.name.length", 60);
        when(this.validator.validateSave(any())).thenReturn(List.of(error));
        assertEquals(List.of(error), this.administration.saveCategory(input, true).errors());
        assertTrue(getDocument(DEV).isNew());
    }

    @Test
    void createAndUpdateLabel() throws Exception
    {
        assertEquals(AdministrationResult.SUCCESS,
            this.administration.saveLabel(new LabelInput("beta", "Beta", false), true));
        XWikiDocument created = getDocument(BETA);
        assertEquals("AppLauncher: label created", created.getComment());
        assertEquals("Beta", created.getTitle());

        assertEquals(AdministrationResult.SUCCESS,
            this.administration.saveLabel(new LabelInput("beta", "Bêta", true), false));

        XWikiDocument document = getDocument(BETA);
        assertTrue(document.isHidden());
        assertEquals("Bêta", document.getTitle());
        assertEquals("AppLauncher: label updated", document.getComment());
        BaseObject label = document.getXObject(AppLauncherModel.LABEL_CLASS);
        assertEquals("Bêta", label.getStringValue(AppLauncherModel.LABEL_TEXT));
        assertEquals(1, label.getIntValue(AppLauncherModel.ARCHIVED));
    }

    @Test
    void labelErrors() throws Exception
    {
        LabelInput input = new LabelInput("beta", "Beta", false);
        assertEquals(AdministrationResult.failure(CatalogError.of("applauncher.administration.label.notFound", "beta")),
            this.administration.saveLabel(input, false));

        this.administration.saveLabel(input, true);
        assertEquals(AdministrationResult.failure(CatalogError.of("applauncher.administration.label.exists", "beta")),
            this.administration.saveLabel(input, true));

        CatalogError error = CatalogError.of("applauncher.validation.label.length", 20);
        when(this.validator.validateSave(any())).thenReturn(List.of(error));
        assertEquals(List.of(error), this.administration.saveLabel(new LabelInput("alpha", "Alpha", false), true).errors());
        assertTrue(getDocument(new DocumentReference(WIKI, AppLauncherModel.LABELS_SPACE, "alpha")).isNew());
    }

    @Test
    void archiveAndDeleteLabel() throws Exception
    {
        this.administration.saveLabel(new LabelInput("beta", "Beta", false), true);

        assertEquals(AdministrationResult.SUCCESS, this.administration.setArchived(CatalogEntryType.LABEL, "beta", true));
        assertEquals("AppLauncher: label archived", getDocument(BETA).getComment());

        CatalogError error = CatalogError.of("applauncher.validation.label.inUse", 2L);
        when(this.validator.validateDeletion(BETA)).thenReturn(List.of(error));
        assertEquals(List.of(error), this.administration.delete(CatalogEntryType.LABEL, "beta").errors());
        assertFalse(getDocument(BETA).isNew());

        when(this.validator.validateDeletion(BETA)).thenReturn(List.of());
        assertEquals(AdministrationResult.SUCCESS, this.administration.delete(CatalogEntryType.LABEL, "beta"));
        assertTrue(getDocument(BETA).isNew());
    }

    @Test
    void archiveAndRestore() throws Exception
    {
        this.administration.saveShortcut(CI_INPUT, true, Optional.empty(), false);

        assertEquals(AdministrationResult.SUCCESS,
            this.administration.setArchived(CatalogEntryType.SHORTCUT, "ci", true));
        XWikiDocument document = getDocument(CI);
        assertEquals(1, document.getXObject(AppLauncherModel.SHORTCUT_CLASS).getIntValue(AppLauncherModel.ARCHIVED));
        assertEquals("AppLauncher: shortcut archived", document.getComment());
        assertEquals("CI", document.getTitle());

        this.administration.setArchived(CatalogEntryType.SHORTCUT, "ci", false);
        document = getDocument(CI);
        assertEquals(0, document.getXObject(AppLauncherModel.SHORTCUT_CLASS).getIntValue(AppLauncherModel.ARCHIVED));
        assertEquals("AppLauncher: shortcut restored", document.getComment());
    }

    @Test
    void archiveErrors() throws Exception
    {
        assertEquals(AdministrationResult.failure(CatalogError.of("applauncher.administration.category.notFound",
            "dev")), this.administration.setArchived(CatalogEntryType.CATEGORY, "dev", true));

        this.administration.saveCategory(new CategoryInput("dev", "Development", 2, false), true);
        CatalogError error = CatalogError.of("applauncher.validation.category.notEmpty", 2L);
        when(this.validator.validateSave(any())).thenReturn(List.of(error));

        assertEquals(List.of(error), this.administration.setArchived(CatalogEntryType.CATEGORY, "dev", true).errors());
        assertEquals(0,
            getDocument(DEV).getXObject(AppLauncherModel.CATEGORY_CLASS).getIntValue(AppLauncherModel.ARCHIVED));
    }

    @Test
    void deleteShortcutAndLogo() throws Exception
    {
        this.administration.saveShortcut(CI_INPUT, true, Optional.of(new LogoInput("ci.png", PNG)), false);

        assertEquals(AdministrationResult.SUCCESS, this.administration.delete(CatalogEntryType.SHORTCUT, "ci"));

        assertTrue(getDocument(CI).isNew());
        assertNull(getDocument(MEDIA).getAttachment("ci.png"));
    }

    @Test
    void deleteShortcutWithoutLogo() throws Exception
    {
        this.administration.saveShortcut(CI_INPUT, true, Optional.empty(), false);

        assertEquals(AdministrationResult.SUCCESS, this.administration.delete(CatalogEntryType.SHORTCUT, "ci"));

        assertTrue(getDocument(CI).isNew());
        assertTrue(getDocument(MEDIA).isNew());
    }

    @Test
    void deleteErrors() throws Exception
    {
        assertEquals(
            AdministrationResult.failure(CatalogError.of("applauncher.administration.shortcut.notFound", "ci")),
            this.administration.delete(CatalogEntryType.SHORTCUT, "ci"));

        this.administration.saveCategory(new CategoryInput("dev", "Development", 2, false), true);
        CatalogError error = CatalogError.of("applauncher.validation.category.notEmpty", 2L);
        when(this.validator.validateDeletion(DEV)).thenReturn(List.of(error));

        assertEquals(List.of(error), this.administration.delete(CatalogEntryType.CATEGORY, "dev").errors());
        assertFalse(getDocument(DEV).isNew());
    }

    @Test
    void proposeId() throws Exception
    {
        when(this.store.getCatalog(WIKI)).thenReturn(new CatalogSnapshot(
            List.of(new Category("dev", "Development", 1, false)), List.of(new Label("beta", "Beta", false)),
            List.of(CatalogSnapshotTest.shortcut("ci", "CI", "dev", false, false))));
        // A page that is not part of the catalog, for example because of invalid data.
        XWikiDocument invalid = new XWikiDocument(new DocumentReference(WIKI, AppLauncherModel.SHORTCUTS_SPACE,
            "ci-2"));
        this.oldcore.getSpyXWiki().saveDocument(invalid, this.xcontext);

        assertEquals("git-lab", this.administration.proposeId(CatalogEntryType.SHORTCUT, "Git Lab"));
        assertEquals("ci-3", this.administration.proposeId(CatalogEntryType.SHORTCUT, "CI"));
        assertEquals("ci", this.administration.proposeId(CatalogEntryType.CATEGORY, "CI"));
        assertEquals("dev-2", this.administration.proposeId(CatalogEntryType.CATEGORY, "Dév"));
        assertEquals("beta-2", this.administration.proposeId(CatalogEntryType.LABEL, "Beta"));
        assertEquals("", this.administration.proposeId(CatalogEntryType.SHORTCUT, "!"));
    }

    private XWikiDocument getDocument(DocumentReference reference) throws XWikiException
    {
        return this.oldcore.getSpyXWiki().getDocument(reference, this.xcontext);
    }

    @Test
    void creationDateIsSetOnCreationOnly() throws Exception
    {
        Date before = new Date();
        this.administration.saveShortcut(CI_INPUT, true, Optional.empty(), false);
        Date created = getDocument(CI).getXObject(AppLauncherModel.SHORTCUT_CLASS)
            .getDateValue(AppLauncherModel.SHORTCUT_CREATION_DATE);
        assertNotNull(created);
        assertFalse(created.before(new Date(before.getTime() - 1000)));

        this.administration.saveShortcut(new ShortcutInput("ci", "CI server", "", "dev", "https://ci.example.org", false,
            false), false, Optional.empty(), false);

        assertEquals(created, getDocument(CI).getXObject(AppLauncherModel.SHORTCUT_CLASS)
            .getDateValue(AppLauncherModel.SHORTCUT_CREATION_DATE));
    }

    @Test
    void saveSettings() throws Exception
    {
        DocumentReference reference = new DocumentReference(AppLauncherModel.SETTINGS_DOCUMENT, WIKI_REFERENCE);

        assertEquals(AdministrationResult.SUCCESS, this.administration.saveSettings(30));
        XWikiDocument document = getDocument(reference);
        assertTrue(document.isHidden());
        assertEquals("AppLauncher: settings updated", document.getComment());
        assertEquals(30, document.getXObject(AppLauncherModel.SETTINGS_CLASS)
            .getIntValue(AppLauncherModel.SETTINGS_NEW_DURATION));

        // The settings object is reused.
        assertEquals(AdministrationResult.SUCCESS, this.administration.saveSettings(0));
        document = getDocument(reference);
        assertEquals(1, document.getXObjects(AppLauncherModel.SETTINGS_CLASS).size());
        assertEquals(0, document.getXObject(AppLauncherModel.SETTINGS_CLASS)
            .getIntValue(AppLauncherModel.SETTINGS_NEW_DURATION, -1));
    }

    @Test
    void saveSettingsOutOfRange() throws Exception
    {
        AdministrationResult expected = AdministrationResult.failure(
            CatalogError.of("applauncher.administration.settings.duration", AppLauncherModel.MAX_NEW_DURATION));

        assertEquals(expected, this.administration.saveSettings(-1));
        assertEquals(expected, this.administration.saveSettings(AppLauncherModel.MAX_NEW_DURATION + 1));
        assertTrue(getDocument(new DocumentReference(AppLauncherModel.SETTINGS_DOCUMENT, WIKI_REFERENCE)).isNew());
    }

    @Test
    void newDuration() throws Exception
    {
        when(this.store.getCatalog(WIKI)).thenReturn(new CatalogSnapshot(List.of(), List.of(), List.of(), 21));

        assertEquals(21, this.administration.getNewDuration());

        doThrow(AccessDeniedException.class).when(this.authorization).checkAccess(Right.ADMIN, WIKI_REFERENCE);
        assertThrows(AccessDeniedException.class, () -> this.administration.getNewDuration());
        assertThrows(AccessDeniedException.class, () -> this.administration.saveSettings(5));
    }
}
