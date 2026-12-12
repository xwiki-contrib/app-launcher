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
import java.util.Arrays;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.xwiki.contrib.applauncher.Category;
import org.xwiki.contrib.applauncher.Label;
import org.xwiki.localization.ContextualLocalizationManager;
import org.xwiki.model.reference.DocumentReference;
import org.xwiki.test.junit5.mockito.InjectMockComponents;
import org.xwiki.test.junit5.mockito.MockComponent;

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
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.spy;
import static org.mockito.Mockito.when;

/**
 * Unit tests for {@link CatalogValidator}.
 *
 * @version $Id$
 */
@OldcoreTest
@ReferenceComponentList
class CatalogValidatorTest
{
    private static final String WIKI = CatalogTestDocuments.WIKI;

    private static final String URL = "https://ci.example.org";

    private static final byte[] PNG = { (byte) 0x89, 'P', 'N', 'G', '\r', '\n', 0x1A, '\n', 0, 0, 0, 0 };

    private static final byte[] JPEG = { (byte) 0xFF, (byte) 0xD8, (byte) 0xFF, (byte) 0xE0, 0, 0, 0, 0 };

    private static final byte[] WEBP = { 'R', 'I', 'F', 'F', 0, 0, 0, 0, 'W', 'E', 'B', 'P' };

    private static final byte[] SVG = "<svg xmlns=\"http://www.w3.org/2000/svg\"/>".getBytes();

    @InjectMockitoOldcore
    private MockitoOldcore oldcore;

    @InjectMockComponents
    private CatalogValidator validator;

    @MockComponent
    private CatalogStore store;

    @MockComponent
    private ContextualLocalizationManager localization;

    @BeforeEach
    void setUp()
    {
        when(this.store.getCatalog(WIKI)).thenReturn(new CatalogSnapshot(
            List.of(new Category("dev", "Development", 1, false), new Category("old", "Legacy", 2, true)),
            List.of(new Label("beta", "Beta", false), new Label("deprecated", "Deprecated", true)),
            List.of(CatalogSnapshotTest.labeled("ci", "beta", false),
                CatalogSnapshotTest.labeled("git", "beta", false),
                CatalogSnapshotTest.shortcut("legacy", "Legacy", "old", false, true))));
    }

    // Shortcuts

    @Test
    void validShortcut()
    {
        XWikiDocument document = shortcut("ci", "CI", "dev", URL);
        BaseObject object = document.getXObject(AppLauncherModel.SHORTCUT_CLASS);
        object.setLargeStringValue(AppLauncherModel.SHORTCUT_DESCRIPTION, "d".repeat(200));
        object.setStringValue(AppLauncherModel.SHORTCUT_ICON, "ci.webp");

        assertEquals(List.of(), this.validator.validateSave(document));
    }

    @ParameterizedTest
    @ValueSource(strings = { "CI", "my ci", "café", "c", "my_ci", "my.ci" })
    void shortcutWithInvalidIdentifier(String id)
    {
        assertEquals(List.of(CatalogError.of("applauncher.validation.id.invalid", id)),
            this.validator.validateSave(shortcut(id, "CI", "dev", URL)));
    }

    @Test
    void shortcutWithIdentifierOfMaximumLength()
    {
        assertEquals(List.of(), this.validator.validateSave(shortcut("a".repeat(50), "CI", "dev", URL)));
        assertEquals(List.of(CatalogError.of("applauncher.validation.id.invalid", "a".repeat(51))),
            this.validator.validateSave(shortcut("a".repeat(51), "CI", "dev", URL)));
    }

    @Test
    void shortcutWithInvalidName()
    {
        CatalogError error = CatalogError.of("applauncher.validation.name.length", 60);

        assertEquals(List.of(error), this.validator.validateSave(shortcut("ci", "", "dev", URL)));
        assertEquals(List.of(error), this.validator.validateSave(shortcut("ci", "  ", "dev", URL)));
        assertEquals(List.of(error), this.validator.validateSave(shortcut("ci", "n".repeat(61), "dev", URL)));
        assertEquals(List.of(), this.validator.validateSave(shortcut("ci", "n".repeat(60), "dev", URL)));
    }

    @Test
    void shortcutWithTooLongDescription()
    {
        XWikiDocument document = shortcut("ci", "CI", "dev", URL);
        document.getXObject(AppLauncherModel.SHORTCUT_CLASS).setLargeStringValue(AppLauncherModel.SHORTCUT_DESCRIPTION,
            "d".repeat(201));

        assertEquals(List.of(CatalogError.of("applauncher.validation.shortcut.description.length", 200)),
            this.validator.validateSave(document));
    }

    @ParameterizedTest
    @ValueSource(strings = { "javascript:alert(1)", "data:text/html,test", "ftp://files.example.org",
        "/relative/path" })
    void shortcutWithInvalidUrl(String url)
    {
        assertEquals(List.of(CatalogError.of("applauncher.validation.shortcut.url.invalid", url)),
            this.validator.validateSave(shortcut("ci", "CI", "dev", url)));
    }

    @Test
    void shortcutWithCredentialsInUrl()
    {
        assertEquals(List.of(CatalogError.of("applauncher.validation.shortcut.url.credentials")),
            this.validator.validateSave(shortcut("ci", "CI", "dev", "https://user:pass@ci.example.org")));
    }

    @Test
    void shortcutWithLabel()
    {
        XWikiDocument document = shortcut("ci", "CI", "dev", URL);
        BaseObject object = document.getXObject(AppLauncherModel.SHORTCUT_CLASS);

        object.setStringValue(AppLauncherModel.SHORTCUT_LABEL, "beta");
        assertEquals(List.of(), this.validator.validateSave(document));

        object.setStringValue(AppLauncherModel.SHORTCUT_LABEL, "missing");
        assertEquals(List.of(CatalogError.of("applauncher.validation.shortcut.label.unknown", "missing")),
            this.validator.validateSave(document));
    }

    @Test
    void shortcutWithArchivedLabel()
    {
        XWikiDocument document = shortcut("ci", "CI", "dev", URL);
        BaseObject object = document.getXObject(AppLauncherModel.SHORTCUT_CLASS);
        object.setStringValue(AppLauncherModel.SHORTCUT_LABEL, "deprecated");

        assertEquals(List.of(CatalogError.of("applauncher.validation.shortcut.label.archived", "Deprecated")),
            this.validator.validateSave(document));

        // An archived shortcut may keep an archived label.
        object.setIntValue(AppLauncherModel.ARCHIVED, 1);
        assertEquals(List.of(), this.validator.validateSave(document));
    }

    @Test
    void shortcutWithMissingOrUnknownCategory()
    {
        assertEquals(List.of(CatalogError.of("applauncher.validation.shortcut.category.missing")),
            this.validator.validateSave(shortcut("ci", "CI", "", URL)));
        assertEquals(List.of(CatalogError.of("applauncher.validation.shortcut.category.unknown", "missing")),
            this.validator.validateSave(shortcut("ci", "CI", "missing", URL)));
    }

    @Test
    void shortcutInArchivedCategory()
    {
        XWikiDocument document = shortcut("ci", "CI", "old", URL);

        assertEquals(List.of(CatalogError.of("applauncher.validation.shortcut.category.archived", "Legacy")),
            this.validator.validateSave(document));

        // An archived shortcut may stay in an archived category.
        document.getXObject(AppLauncherModel.SHORTCUT_CLASS).setIntValue(AppLauncherModel.ARCHIVED, 1);
        assertEquals(List.of(), this.validator.validateSave(document));
    }

    @ParameterizedTest
    @ValueSource(strings = { "git.png", "ci.svg", "ci.gif", "ci", "ci.png.exe", "../ci.png" })
    void shortcutWithInvalidIconName(String icon)
    {
        XWikiDocument document = shortcut("ci", "CI", "dev", URL);
        document.getXObject(AppLauncherModel.SHORTCUT_CLASS).setStringValue(AppLauncherModel.SHORTCUT_ICON, icon);

        assertEquals(List.of(CatalogError.of("applauncher.validation.shortcut.icon.invalid", "ci")),
            this.validator.validateSave(document));
    }

    @Test
    void shortcutPageWithSeveralObjects()
    {
        XWikiDocument document = shortcut("ci", "CI", "dev", URL);
        document.addXObject(CatalogTestDocuments.newObject(AppLauncherModel.SHORTCUT_CLASS));

        assertEquals(List.of(CatalogError.of("applauncher.validation.multipleObjects")),
            this.validator.validateSave(document));
    }

    @Test
    void shortcutWithSeveralErrors()
    {
        assertEquals(List.of(CatalogError.of("applauncher.validation.id.invalid", "CI"),
            CatalogError.of("applauncher.validation.name.length", 60),
            CatalogError.of("applauncher.validation.shortcut.url.missing"),
            CatalogError.of("applauncher.validation.shortcut.category.missing")),
            this.validator.validateSave(shortcut("CI", "", "", "")));
    }

    @Test
    void pageWithoutCatalogObjectIsIgnored()
    {
        assertEquals(List.of(), this.validator.validateSave(
            new XWikiDocument(new DocumentReference(WIKI, AppLauncherModel.LABELS_SPACE, "WebHome"))));
        assertEquals(List.of(), this.validator.validateSave(
            new XWikiDocument(new DocumentReference(WIKI, AppLauncherModel.SHORTCUTS_SPACE, "WebHome"))));
        assertEquals(List.of(), this.validator.validateSave(
            new XWikiDocument(new DocumentReference(WIKI, AppLauncherModel.CATEGORIES_SPACE, "WebHome"))));
        assertEquals(List.of(),
            this.validator.validateSave(new XWikiDocument(new DocumentReference(WIKI, "Main", "WebHome"))));
    }

    // Categories

    @Test
    void validCategory()
    {
        assertEquals(List.of(),
            this.validator.validateSave(CatalogTestDocuments.categoryDocument(WIKI, "ops", "Operations", 3, false)));
    }

    @Test
    void categoryWithInvalidIdentifierAndLabel()
    {
        assertEquals(
            List.of(CatalogError.of("applauncher.validation.id.invalid", "Ops"),
                CatalogError.of("applauncher.validation.name.length", 60)),
            this.validator.validateSave(CatalogTestDocuments.categoryDocument(WIKI, "Ops", "", 3, false)));
    }

    @Test
    void archivingCategory()
    {
        assertEquals(List.of(CatalogError.of("applauncher.validation.category.notEmpty", 2L)),
            this.validator.validateSave(CatalogTestDocuments.categoryDocument(WIKI, "dev", "Development", 1, true)));
        // Only archived shortcuts left in the category.
        assertEquals(List.of(),
            this.validator.validateSave(CatalogTestDocuments.categoryDocument(WIKI, "old", "Legacy", 2, true)));
    }

    @Test
    void categoryPageWithSeveralObjects()
    {
        XWikiDocument document = CatalogTestDocuments.categoryDocument(WIKI, "ops", "Operations", 3, false);
        document.addXObject(CatalogTestDocuments.newObject(AppLauncherModel.CATEGORY_CLASS));

        assertEquals(List.of(CatalogError.of("applauncher.validation.multipleObjects")),
            this.validator.validateSave(document));
    }

    @Test
    void deletingCategory()
    {
        assertEquals(List.of(CatalogError.of("applauncher.validation.category.notEmpty", 2L)), this.validator
            .validateDeletion(new DocumentReference(WIKI, AppLauncherModel.CATEGORIES_SPACE, "dev")));
        assertEquals(List.of(), this.validator
            .validateDeletion(new DocumentReference(WIKI, AppLauncherModel.CATEGORIES_SPACE, "old")));
    }

    @Test
    void deletingOtherPages()
    {
        assertEquals(List.of(),
            this.validator.validateDeletion(new DocumentReference(WIKI, AppLauncherModel.SHORTCUTS_SPACE, "ci")));
        assertEquals(List.of(), this.validator.validateDeletion(new DocumentReference(WIKI, "Main", "WebHome")));
    }

    // Labels

    @Test
    void validLabel()
    {
        assertEquals(List.of(),
            this.validator.validateSave(CatalogTestDocuments.labelDocument(WIKI, "new", "N".repeat(20), false)));
    }

    @Test
    void labelWithInvalidIdentifierAndText()
    {
        CatalogError length = CatalogError.of("applauncher.validation.label.length", 20);

        assertEquals(List.of(CatalogError.of("applauncher.validation.id.invalid", "New"), length),
            this.validator.validateSave(CatalogTestDocuments.labelDocument(WIKI, "New", " ", false)));
        assertEquals(List.of(length),
            this.validator.validateSave(CatalogTestDocuments.labelDocument(WIKI, "new", "N".repeat(21), false)));
    }

    @Test
    void archivingLabel()
    {
        assertEquals(List.of(CatalogError.of("applauncher.validation.label.inUse", 2L)),
            this.validator.validateSave(CatalogTestDocuments.labelDocument(WIKI, "beta", "Beta", true)));
        // The label is only used by archived shortcuts, or not used at all.
        assertEquals(List.of(),
            this.validator.validateSave(CatalogTestDocuments.labelDocument(WIKI, "deprecated", "Deprecated", true)));
    }

    @Test
    void labelPageWithSeveralObjects()
    {
        XWikiDocument document = CatalogTestDocuments.labelDocument(WIKI, "new", "New", false);
        document.addXObject(CatalogTestDocuments.newObject(AppLauncherModel.LABEL_CLASS));

        assertEquals(List.of(CatalogError.of("applauncher.validation.multipleObjects")),
            this.validator.validateSave(document));
    }

    @Test
    void deletingLabel()
    {
        assertEquals(List.of(CatalogError.of("applauncher.validation.label.inUse", 2L)), this.validator
            .validateDeletion(new DocumentReference(WIKI, AppLauncherModel.LABELS_SPACE, "beta")));
        assertEquals(List.of(), this.validator
            .validateDeletion(new DocumentReference(WIKI, AppLauncherModel.LABELS_SPACE, "deprecated")));
    }

    // Logos

    @Test
    void validLogos() throws IOException
    {
        XWikiDocument media = media();
        attach(media, "ci.png", PNG);
        attach(media, "git.jpg", JPEG);
        attach(media, "wiki.JPEG", JPEG);
        attach(media, "monitoring.webp", WEBP);

        assertEquals(List.of(), this.validator.validateSave(media));
    }

    @Test
    void svgLogo() throws IOException
    {
        XWikiDocument media = media();
        attach(media, "ci.svg", SVG);

        assertEquals(List.of(CatalogError.of("applauncher.validation.logo.type", "ci.svg")),
            this.validator.validateSave(media));
    }

    @Test
    void logoWithContentNotMatchingExtension() throws IOException
    {
        XWikiDocument media = media();
        attach(media, "ci.png", SVG);
        attach(media, "git.webp", Arrays.copyOf(WEBP, 8));
        attach(media, "wiki.jpg", PNG);

        assertEquals(List.of(CatalogError.of("applauncher.validation.logo.content", "ci.png"),
            CatalogError.of("applauncher.validation.logo.content", "git.webp"),
            CatalogError.of("applauncher.validation.logo.content", "wiki.jpg")), this.validator.validateSave(media));
    }

    @Test
    void logoShorterThanSignature() throws IOException
    {
        XWikiDocument media = media();
        attach(media, "ci.png", Arrays.copyOf(PNG, 2));

        assertEquals(List.of(CatalogError.of("applauncher.validation.logo.content", "ci.png")),
            this.validator.validateSave(media));
    }

    @Test
    void unreadableLogo() throws Exception
    {
        XWikiDocument media = media();
        XWikiAttachment attachment = spy(new XWikiAttachment(media, "ci.png"));
        doReturn(10L).when(attachment).getLongSize();
        doReturn(true).when(attachment).isContentDirty();
        doThrow(new XWikiException(0, 0, "Store error")).when(attachment)
            .getContentInputStream(any(XWikiContext.class));
        media.setAttachment(attachment);

        assertEquals(List.of(CatalogError.of("applauncher.validation.logo.content", "ci.png")),
            this.validator.validateSave(media));
    }

    @Test
    void replacedLogoIsChecked() throws IOException
    {
        XWikiDocument original = media();
        attach(original, "ci.png", PNG);
        XWikiDocument media = media();
        attach(media, "ci.png", SVG);
        media.setOriginalDocument(original);

        assertEquals(List.of(CatalogError.of("applauncher.validation.logo.content", "ci.png")),
            this.validator.validateSave(media));
    }

    @Test
    void tooLargeLogo() throws IOException
    {
        XWikiDocument media = media();
        attach(media, "ci.png", Arrays.copyOf(PNG, 512 * 1024));
        attach(media, "git.png", Arrays.copyOf(PNG, 512 * 1024 + 1));

        assertEquals(List.of(CatalogError.of("applauncher.validation.logo.size", "git.png", 512)),
            this.validator.validateSave(media));
    }

    @Test
    void unchangedLogosAreNotChecked() throws IOException
    {
        XWikiDocument original = media();
        attach(original, "old.svg", SVG);
        XWikiDocument media = media();
        XWikiAttachment unchanged = attach(media, "old.svg", SVG);
        unchanged.getAttachment_content().setContentDirty(false);
        attach(media, "ci.png", PNG);
        media.setOriginalDocument(original);

        assertEquals(List.of(), this.validator.validateSave(media));
    }

    // Messages

    @Test
    void getMessage()
    {
        when(this.localization.getTranslationPlain("applauncher.validation.logo.size", "ci.png", 512))
            .thenReturn("The logo [ci.png] must not exceed 512 KB.");

        assertEquals("The logo [ci.png] must not exceed 512 KB.",
            this.validator.getMessage(CatalogError.of("applauncher.validation.logo.size", "ci.png", 512)));
        assertEquals("applauncher.validation.shortcut.url.missing",
            this.validator.getMessage(CatalogError.of("applauncher.validation.shortcut.url.missing")));
    }

    private XWikiDocument shortcut(String id, String name, String categoryId, String url)
    {
        return CatalogTestDocuments.shortcutDocument(WIKI, id, name, categoryId, url);
    }

    private XWikiDocument media()
    {
        return new XWikiDocument(new DocumentReference(AppLauncherModel.MEDIA_DOCUMENT,
            new org.xwiki.model.reference.WikiReference(WIKI)));
    }

    private XWikiAttachment attach(XWikiDocument document, String fileName, byte[] content) throws IOException
    {
        XWikiAttachment attachment = new XWikiAttachment(document, fileName);
        attachment.setContent(new ByteArrayInputStream(content));
        document.setAttachment(attachment);
        return attachment;
    }
}
