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

import java.net.URI;
import java.util.List;
import java.util.Optional;

import javax.inject.Named;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.RegisterExtension;
import org.xwiki.contrib.applauncher.AppLauncherException;
import org.xwiki.contrib.applauncher.AppLauncherException.Reason;
import org.xwiki.contrib.applauncher.Shortcut;
import org.xwiki.contrib.applauncher.ShortcutCatalog;
import org.xwiki.contrib.applauncher.ShortcutReference;
import org.xwiki.contrib.applauncher.ShortcutResolver;
import org.xwiki.model.reference.DocumentReference;
import org.xwiki.test.LogLevel;
import org.xwiki.test.junit5.LogCaptureExtension;
import org.xwiki.test.junit5.mockito.InjectMockComponents;
import org.xwiki.test.junit5.mockito.MockComponent;
import org.xwiki.user.UserReference;
import org.xwiki.user.UserReferenceResolver;

import com.xpn.xwiki.XWikiContext;
import com.xpn.xwiki.XWikiException;
import com.xpn.xwiki.doc.XWikiDocument;
import com.xpn.xwiki.objects.BaseObject;
import com.xpn.xwiki.test.MockitoOldcore;
import com.xpn.xwiki.test.junit5.mockito.InjectMockitoOldcore;
import com.xpn.xwiki.test.junit5.mockito.OldcoreTest;
import com.xpn.xwiki.test.reference.ReferenceComponentList;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyBoolean;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/**
 * Unit tests for {@link DefaultUserFavoritesManager}.
 *
 * @version $Id$
 */
@OldcoreTest
@ReferenceComponentList
class DefaultUserFavoritesManagerTest
{
    private static final String WIKI = CatalogTestDocuments.WIKI;

    private static final DocumentReference ALICE = new DocumentReference(WIKI, "XWiki", "Alice");

    private static final DocumentReference BOB = new DocumentReference(WIKI, "XWiki", "Bob");

    private static final Shortcut CI = shortcut("ci", true, false);

    private static final Shortcut MONITORING = shortcut("monitoring", true, false);

    private static final Shortcut GIT = shortcut("git", false, false);

    private static final Shortcut LEGACY = shortcut("legacy", false, true);

    @InjectMockitoOldcore
    private MockitoOldcore oldcore;

    @InjectMockComponents
    private DefaultUserFavoritesManager manager;

    @MockComponent
    private ShortcutCatalog catalog;

    @MockComponent
    private ShortcutResolver resolver;

    @MockComponent
    @Named("document")
    private UserReferenceResolver<DocumentReference> userReferenceResolver;

    @RegisterExtension
    private LogCaptureExtension logCapture = new LogCaptureExtension(LogLevel.WARN);

    private final UserReference aliceUserReference = mock(UserReference.class);

    private XWikiContext xcontext;

    @BeforeEach
    void setUp() throws Exception
    {
        this.xcontext = this.oldcore.getXWikiContext();
        this.xcontext.setWikiId(WIKI);
        this.xcontext.setUserReference(ALICE);
        when(this.userReferenceResolver.resolve(ALICE)).thenReturn(this.aliceUserReference);
        when(this.catalog.getDefaultShortcuts()).thenReturn(List.of(CI, MONITORING));
        for (Shortcut shortcut : List.of(CI, MONITORING, GIT, LEGACY)) {
            when(this.catalog.getShortcut(shortcut.id())).thenReturn(Optional.of(shortcut));
        }
        when(this.catalog.getShortcut("unknown")).thenReturn(Optional.empty());
        this.oldcore.getSpyXWiki().saveDocument(new XWikiDocument(ALICE), this.xcontext);
    }

    @Test
    void guestHasNoStoredFavoritesAndSeesDefaultShortcuts()
    {
        when(this.resolver.resolve(List.of(app("ci"), app("monitoring")), null)).thenReturn(List.of(CI, MONITORING));

        assertEquals(List.of(), this.manager.getStoredFavorites(null));
        assertEquals(List.of(CI, MONITORING), this.manager.getDisplayedFavorites(null));
    }

    @Test
    void userWithoutFavoritesSeesDefaultShortcuts()
    {
        when(this.resolver.resolve(List.of(app("ci"), app("monitoring")), ALICE))
            .thenReturn(List.of(CI, MONITORING));

        assertEquals(List.of(), this.manager.getStoredFavorites(ALICE));
        assertEquals(List.of(CI, MONITORING), this.manager.getDisplayedFavorites(ALICE));
    }

    @Test
    void storedFavoritesWithoutFormatVersionAreReadAsVersion1() throws Exception
    {
        storeFavorites(ALICE, "app:git, ,app:ci,,invalid,app:Bad,perso:notes", null);

        assertEquals(List.of(app("git"), app("ci"), new ShortcutReference("perso", "notes")),
            this.manager.getStoredFavorites(ALICE));
        assertEquals(0, this.logCapture.size());
    }

    @Test
    void storedFavoritesWithAnEmptyValue() throws Exception
    {
        storeFavorites(ALICE, null, 1);

        assertEquals(List.of(), this.manager.getStoredFavorites(ALICE));
    }

    @Test
    void storedFavoritesWithUnsupportedFormatVersion() throws Exception
    {
        storeFavorites(ALICE, "app:git", 2);

        assertEquals(List.of(app("git")), this.manager.getStoredFavorites(ALICE));
        assertEquals("Unsupported format version [2] of the favorites of user [xwiki:XWiki.Alice]: read as version "
            + "[1].", this.logCapture.getMessage(0));
    }

    @Test
    void storedFavoritesCannotBeRead() throws Exception
    {
        when(this.oldcore.getSpyXWiki().getDocument(BOB, this.xcontext))
            .thenThrow(new XWikiException(0, 0, "Store error"));

        assertEquals(List.of(), this.manager.getStoredFavorites(BOB));
        assertTrue(this.logCapture.getMessage(0).startsWith("Failed to read the favorites of user [xwiki:XWiki.Bob]."));
    }

    @Test
    void missingDefaultShortcutsAreDisplayedFirst() throws Exception
    {
        storeFavorites(ALICE, "app:git,app:monitoring,app:legacy", 1);
        List<Shortcut> displayed = List.of(CI, GIT, MONITORING);
        when(this.resolver.resolve(List.of(app("ci"), app("git"), app("monitoring"), app("legacy")), ALICE))
            .thenReturn(displayed);

        assertSame(displayed, this.manager.getDisplayedFavorites(ALICE));
    }

    @Test
    void setFavorites() throws Exception
    {
        List<Shortcut> displayed = List.of(CI, GIT);
        when(this.resolver.resolve(List.of(app("monitoring"), app("git"), app("legacy"), app("ci")), ALICE))
            .thenReturn(displayed);

        List<Shortcut> result = this.manager.setFavorites(ALICE, List.of(app("git"), app("git"),
            new ShortcutReference("perso", "notes"), app("unknown"), app("legacy"), app("ci")));

        assertSame(displayed, result);
        XWikiDocument profile = getDocument(ALICE);
        BaseObject favorites = profile.getXObject(AppLauncherModel.USER_FAVORITES_CLASS);
        assertEquals("app:monitoring,app:git,app:legacy,app:ci",
            favorites.getLargeStringValue(AppLauncherModel.FAVORITES_SHORTCUTS));
        assertEquals(1, favorites.getIntValue(AppLauncherModel.FAVORITES_FORMAT_VERSION));
        assertTrue(profile.isMinorEdit());
        assertEquals("AppLauncher: favorites updated", profile.getComment());
        assertSame(this.aliceUserReference, profile.getAuthors().getOriginalMetadataAuthor());
        assertSame(this.aliceUserReference, profile.getAuthors().getEffectiveMetadataAuthor());
    }

    @Test
    void setFavoritesUpdatesTheExistingObject() throws Exception
    {
        storeFavorites(ALICE, "app:git", 1);

        this.manager.setFavorites(ALICE, List.of(app("ci"), app("monitoring")));

        XWikiDocument profile = getDocument(ALICE);
        assertEquals(1, profile.getXObjects(AppLauncherModel.USER_FAVORITES_CLASS).size());
        assertEquals("app:ci,app:monitoring", profile.getXObject(AppLauncherModel.USER_FAVORITES_CLASS)
            .getLargeStringValue(AppLauncherModel.FAVORITES_SHORTCUTS));
    }

    /**
     * The favorites window only knows the displayed favorites: saving them must not lose the archived ones.
     */
    @Test
    void setFavoritesKeepsStoredArchivedShortcuts() throws Exception
    {
        when(this.catalog.getShortcut("old")).thenReturn(Optional.of(shortcut("old", false, true)));
        storeFavorites(ALICE, "app:legacy,app:ci,app:git,app:unknown,perso:notes,app:old", 1);

        this.manager.setFavorites(ALICE, List.of(app("git"), app("old"), app("ci")));

        assertEquals("app:monitoring,app:git,app:old,app:ci,app:legacy", getDocument(ALICE)
            .getXObject(AppLauncherModel.USER_FAVORITES_CLASS).getLargeStringValue(AppLauncherModel.FAVORITES_SHORTCUTS));
    }

    @Test
    void guestCannotSetFavorites() throws Exception
    {
        this.xcontext.setUserReference(null);

        AppLauncherException exception =
            assertThrows(AppLauncherException.class, () -> this.manager.setFavorites(null, List.of()));

        assertEquals(Reason.FORBIDDEN, exception.getReason());
        assertEquals("The favorites of user [null] can only be modified by that user.", exception.getMessage());
    }

    @Test
    void userCannotSetTheFavoritesOfAnotherUser() throws Exception
    {
        this.oldcore.getSpyXWiki().saveDocument(new XWikiDocument(BOB), this.xcontext);

        AppLauncherException exception =
            assertThrows(AppLauncherException.class, () -> this.manager.setFavorites(BOB, List.of(app("git"))));

        assertEquals(Reason.FORBIDDEN, exception.getReason());
        assertEquals("The favorites of user [xwiki:XWiki.Bob] can only be modified by that user.",
            exception.getMessage());
        assertNull(getDocument(BOB).getXObject(AppLauncherModel.USER_FAVORITES_CLASS));
    }

    @Test
    void setFavoritesWithoutProfile()
    {
        this.xcontext.setUserReference(BOB);

        AppLauncherException exception =
            assertThrows(AppLauncherException.class, () -> this.manager.setFavorites(BOB, List.of(app("git"))));

        assertEquals(Reason.NOT_FOUND, exception.getReason());
    }

    @Test
    void setFavoritesCannotSave() throws Exception
    {
        XWikiException cause = new XWikiException(0, 0, "Store error");
        doThrow(cause).when(this.oldcore.getSpyXWiki()).saveDocument(any(), anyString(), anyBoolean(), any());

        AppLauncherException exception =
            assertThrows(AppLauncherException.class, () -> this.manager.setFavorites(ALICE, List.of(app("git"))));

        assertEquals(Reason.ERROR, exception.getReason());
        assertSame(cause, exception.getCause());
    }

    private void storeFavorites(DocumentReference user, String shortcuts, Integer formatVersion) throws Exception
    {
        XWikiDocument profile = getDocument(user);
        BaseObject favorites = CatalogTestDocuments.newObject(AppLauncherModel.USER_FAVORITES_CLASS);
        if (shortcuts != null) {
            favorites.setLargeStringValue(AppLauncherModel.FAVORITES_SHORTCUTS, shortcuts);
        }
        if (formatVersion != null) {
            favorites.setIntValue(AppLauncherModel.FAVORITES_FORMAT_VERSION, formatVersion);
        }
        profile.addXObject(favorites);
        this.oldcore.getSpyXWiki().saveDocument(profile, this.xcontext);
    }

    private XWikiDocument getDocument(DocumentReference reference) throws XWikiException
    {
        return this.oldcore.getSpyXWiki().getDocument(reference, this.xcontext);
    }

    private static ShortcutReference app(String id)
    {
        return new ShortcutReference(AppShortcutSource.HINT, id);
    }

    private static Shortcut shortcut(String id, boolean byDefault, boolean archived)
    {
        return new Shortcut(id, id, "", "dev", URI.create("https://" + id + ".example.org"), Optional.empty(),
            byDefault, archived);
    }
}
