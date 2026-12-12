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
package org.xwiki.contrib.applauncher.internal.macro;

import java.net.URI;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.xwiki.bridge.DocumentAccessBridge;
import org.xwiki.component.util.DefaultParameterizedType;
import org.xwiki.contrib.applauncher.DisplayMode;
import org.xwiki.contrib.applauncher.Shortcut;
import org.xwiki.contrib.applauncher.ShortcutCatalog;
import org.xwiki.contrib.applauncher.ShortcutLayout;
import org.xwiki.contrib.applauncher.ShortcutList;
import org.xwiki.contrib.applauncher.ShortcutListSource;
import org.xwiki.contrib.applauncher.ShortcutReference;
import org.xwiki.contrib.applauncher.ShortcutResolver;
import org.xwiki.contrib.applauncher.UserFavoritesManager;
import org.xwiki.model.reference.DocumentReference;
import org.xwiki.model.reference.DocumentReferenceResolver;
import org.xwiki.properties.BeanManager;
import org.xwiki.rendering.block.Block;
import org.xwiki.rendering.block.GroupBlock;
import org.xwiki.rendering.block.LinkBlock;
import org.xwiki.rendering.block.MacroBlock;
import org.xwiki.rendering.block.MetaDataBlock;
import org.xwiki.rendering.block.WordBlock;
import org.xwiki.rendering.block.XDOM;
import org.xwiki.rendering.block.match.ClassBlockMatcher;
import org.xwiki.rendering.listener.MetaData;
import org.xwiki.rendering.macro.AbstractMacro;
import org.xwiki.rendering.macro.Macro;
import org.xwiki.rendering.macro.MacroExecutionException;
import org.xwiki.rendering.macro.descriptor.MacroDescriptor;
import org.xwiki.rendering.macro.descriptor.ParameterDescriptor;
import org.xwiki.rendering.transformation.MacroTransformationContext;
import org.xwiki.security.authorization.ContextualAuthorizationManager;
import org.xwiki.security.authorization.Right;
import org.xwiki.skinx.SkinExtension;
import org.xwiki.test.annotation.AllComponents;
import org.xwiki.test.junit5.mockito.ComponentTest;
import org.xwiki.test.junit5.mockito.InjectComponentManager;
import org.xwiki.test.mockito.MockitoComponentManager;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * Unit tests for {@link AppLauncherMacro}, using the real bean manager and converters so that the descriptor seen by
 * the WYSIWYG macro editor and the parameter conversion are the actual ones. The produced HTML is checked by the
 * rendering tests ({@link AppLauncherMacroReaderTest},
 * {@link AppLauncherMacroContributorTest}, {@link AppLauncherMacroUserTest}, {@link AppLauncherMacroGuestTest}).
 *
 * @version $Id$
 */
@ComponentTest
@AllComponents
class AppLauncherMacroTest
{
    private static final Shortcut DEFAULT_SHORTCUT = new Shortcut("portal", "Portal", "", "dev",
        URI.create("https://portal.example.org"), Optional.empty(), true, false);

    @InjectComponentManager
    private MockitoComponentManager componentManager;

    private Macro<AppLauncherMacroParameters> macro;

    private BeanManager beanManager;

    private final MacroTransformationContext context = new MacroTransformationContext();

    @BeforeEach
    void setUp() throws Exception
    {
        MacroTestFixture.register(this.componentManager, false);
        this.macro = this.componentManager.getInstance(Macro.class, AppLauncherMacro.ID);
        this.beanManager = this.componentManager.getInstance(BeanManager.class);
    }

    @Test
    void descriptor()
    {
        MacroDescriptor descriptor = this.macro.getDescriptor();

        assertNull(descriptor.getContentDescriptor());
        assertEquals(Set.of(AbstractMacro.DEFAULT_CATEGORY_NAVIGATION), descriptor.getDefaultCategories());
        assertFalse(this.macro.supportsInlineMode());
        assertEquals(List.of("source", "display", "title", "limit", "apps"),
            descriptor.getParameterDescriptorMap().values().stream()
                .sorted((a, b) -> Integer.compare(a.getOrder(), b.getOrder())).map(ParameterDescriptor::getId)
                .toList());
        assertEquals(DisplayMode.CARDS, descriptor.getParameterDescriptorMap().get("display").getDefaultValue());
        assertEquals(ShortcutListSource.FAVORITES,
            descriptor.getParameterDescriptorMap().get("source").getDefaultValue());
        assertNull(descriptor.getParameterDescriptorMap().get("limit").getDefaultValue());
    }

    /**
     * The shortcut picker relies on this display type: the macro editor looks for the
     * {@code html_displayer/shortcutlist/edit.vm} template because of it.
     */
    @Test
    void appsParameterIsDisplayedWithShortcutPicker()
    {
        ParameterDescriptor apps = this.macro.getDescriptor().getParameterDescriptorMap().get("apps");

        assertEquals(ShortcutList.class, apps.getDisplayType());
        assertEquals(new DefaultParameterizedType(null, List.class, String.class), apps.getParameterType());
        assertNull(apps.getDefaultValue());
    }

    @Test
    void parametersAreConverted() throws Exception
    {
        AppLauncherMacroParameters parameters = new AppLauncherMacroParameters();
        this.beanManager.populate(parameters,
            Map.of("source", "selection", "apps", "ci,git,monitoring", "display", "cards", "title", "Team tools",
                "limit", "3"));

        assertEquals(ShortcutListSource.SELECTION, parameters.getSource());
        assertEquals(3, parameters.getLimit());

        assertEquals(List.of("ci", "git", "monitoring"), parameters.getApps());
        assertEquals(DisplayMode.CARDS, parameters.getDisplay());
        assertEquals("Team tools", parameters.getTitle());
    }

    @Test
    void invalidIdentifiersAndDuplicatesAreIgnored() throws Exception
    {
        AppLauncherMacroParameters parameters = selection();
        parameters.setApps(Arrays.asList("ci", null, "", " git ", "CI", "<script>", "app:ci", "ci"));

        this.macro.execute(parameters, null, this.context);

        ShortcutResolver resolver = this.componentManager.getInstance(ShortcutResolver.class);
        verify(resolver).resolve(List.of(new ShortcutReference("app", "ci"), new ShortcutReference("app", "git")),
            MacroTestFixture.USER);
    }

    @Test
    void displayModeDefaultsToCards() throws Exception
    {
        AppLauncherMacroParameters parameters = selection();
        parameters.setApps(List.of("ci"));
        parameters.setDisplay(null);

        List<Block> result = this.macro.execute(parameters, null, this.context);

        assertEquals("app-launcher-block app-launcher-cards", ((GroupBlock) result.get(0)).getParameter("class"));
        SkinExtension styleSheets = this.componentManager.getInstance(SkinExtension.class, "ssrx");
        verify(styleSheets).use(AppLauncherBlockRenderer.STYLE_SHEET);
    }

    @Test
    void nothingIsDisplayedNorLoadedWhenThereIsNothingToShow() throws Exception
    {
        AppLauncherMacroParameters parameters = selection();
        parameters.setApps(List.of("archived"));
        parameters.setTitle("Team tools");

        assertEquals(List.of(), this.macro.execute(parameters, null, this.context));
        SkinExtension styleSheets = this.componentManager.getInstance(SkinExtension.class, "ssrx");
        verify(styleSheets, never()).use(AppLauncherBlockRenderer.STYLE_SHEET);
    }

    @Test
    void missingLayoutIsReported() throws Exception
    {
        this.componentManager.unregisterComponent(ShortcutLayout.class, "cards");

        MacroExecutionException exception = assertThrows(MacroExecutionException.class,
            () -> this.macro.execute(selection(), null, this.context));
        assertEquals("No layout is available for the display mode [cards].", exception.getMessage());
    }

    /**
     * When the macro comes from another document (for example an included one), the contributor is whoever can edit
     * that document, not the current one.
     */
    @Test
    void contributorIsCheckedOnSourceDocument() throws Exception
    {
        DocumentReference included = new DocumentReference("xwiki", "Space", "Included");
        DocumentReferenceResolver<String> resolver =
            this.componentManager.getInstance(DocumentReferenceResolver.TYPE_STRING, "current");
        when(resolver.resolve("Space.Included")).thenReturn(included);
        ContextualAuthorizationManager authorization =
            this.componentManager.getInstance(ContextualAuthorizationManager.class);
        when(authorization.hasAccess(Right.EDIT, included)).thenReturn(true);

        MacroBlock macroBlock = new MacroBlock(AppLauncherMacro.ID, Map.of(), false);
        new MetaDataBlock(List.of(macroBlock), MetaData.SOURCE, "Space.Included");
        this.context.setCurrentMacroBlock(macroBlock);

        List<Block> result = this.macro.execute(selection(), null, this.context);

        assertEquals(List.of("applauncher.page.empty"), getWords(result.get(0)));
    }

    @Test
    void contributorIsCheckedOnCurrentDocumentWhenMacroHasNoSource() throws Exception
    {
        ContextualAuthorizationManager authorization =
            this.componentManager.getInstance(ContextualAuthorizationManager.class);
        when(authorization.hasAccess(Right.EDIT, MacroTestFixture.PAGE)).thenReturn(true);
        this.context.setCurrentMacroBlock(new MacroBlock(AppLauncherMacro.ID, Map.of(), false));

        List<Block> result = this.macro.execute(selection(), null, this.context);

        assertEquals(List.of("applauncher.page.empty"), getWords(result.get(0)));
    }

    @Test
    void noContributorWithoutCurrentDocument() throws Exception
    {
        DocumentAccessBridge bridge = this.componentManager.getInstance(DocumentAccessBridge.class);
        when(bridge.getCurrentDocumentReference()).thenReturn(null);

        assertTrue(this.macro.execute(selection(), null, this.context).isEmpty());
    }

    @Test
    void selectionCannotBeChangedFromTheReadingMode() throws Exception
    {
        contributorBlock();
        AppLauncherMacroParameters parameters = selection();
        parameters.setApps(List.of("ci"));

        GroupBlock block = (GroupBlock) this.macro.execute(parameters, null, this.context).get(0);

        assertNull(block.getParameter("data-app-launcher-manage"));
    }

    @Test
    void sourceDefaultsToFavorites() throws Exception
    {
        AppLauncherMacroParameters parameters = new AppLauncherMacroParameters();
        parameters.setSource(null);
        parameters.setApps(List.of("git"));

        GroupBlock block = (GroupBlock) this.macro.execute(parameters, null, this.context).get(0);

        assertEquals("favorites", block.getParameter("data-app-launcher-block"));
        assertEquals(MacroTestFixture.USER_FAVORITES.size(), countLinks(block));
    }

    @Test
    void limitMustBePositive()
    {
        AppLauncherMacroParameters parameters = new AppLauncherMacroParameters();
        parameters.setLimit(0);

        MacroExecutionException exception =
            assertThrows(MacroExecutionException.class, () -> this.macro.execute(parameters, null, this.context));
        assertEquals("The [limit] parameter must be at least 1, got [0].", exception.getMessage());
    }

    @Test
    void limitAboveTheNumberOfFavorites() throws Exception
    {
        AppLauncherMacroParameters parameters = new AppLauncherMacroParameters();
        parameters.setLimit(10);

        GroupBlock block = (GroupBlock) this.macro.execute(parameters, null, this.context).get(0);

        assertEquals(MacroTestFixture.USER_FAVORITES.size(), countLinks(block));
        assertEquals("10", block.getParameter("data-app-launcher-limit"));
    }

    /**
     * An authenticated user must be able to pin shortcuts even without any favorite: the block is displayed with an
     * invitation and the "Manage" button.
     */
    @Test
    void userWithoutFavorites() throws Exception
    {
        UserFavoritesManager favorites = this.componentManager.getInstance(UserFavoritesManager.class);
        when(favorites.getDisplayedFavorites(MacroTestFixture.USER)).thenReturn(List.of());

        GroupBlock block =
            (GroupBlock) this.macro.execute(new AppLauncherMacroParameters(), null, this.context).get(0);

        assertEquals("true", block.getParameter("data-app-launcher-manage"));
        assertNull(block.getParameter("data-app-launcher-limit"));
        assertEquals(List.of("applauncher.user.empty"), getWords(block));
        SkinExtension javaScripts = this.componentManager.getInstance(SkinExtension.class, "jsrx");
        verify(javaScripts).use(AppLauncherMacro.FAVORITES_SCRIPT);
    }

    @Test
    void translationsOfTheFavoritesAreSerializedAsJSON() throws Exception
    {
        GroupBlock block =
            (GroupBlock) this.macro.execute(new AppLauncherMacroParameters(), null, this.context).get(0);

        String translations = block.getParameter("data-app-launcher-l10n");
        assertTrue(translations.startsWith("{\"user\":{\"manage\":\"applauncher.user.manage [{0}, {1}, {2}]\","),
            translations);
        assertTrue(translations.endsWith(
            ",\"empty\":\"applauncher.user.empty [{0}, {1}, {2}]\",\"newWindow\":\"applauncher.shortcut.newWindow "
                + "[{0}, {1}, {2}]\"}}"),
            translations);
    }

    @Test
    void guestWithoutDefaultShortcutsSeesNothing() throws Exception
    {
        guest();
        UserFavoritesManager favorites = this.componentManager.getInstance(UserFavoritesManager.class);
        when(favorites.getDisplayedFavorites(null)).thenReturn(List.of());

        assertEquals(List.of(), this.macro.execute(new AppLauncherMacroParameters(), null, this.context));
        verify(this.componentManager.<SkinExtension>getInstance(SkinExtension.class, "jsrx"), never()).use(any());
    }

    @Test
    void personalExcludesTheDefaultShortcutsBeforeApplyingTheLimit() throws Exception
    {
        UserFavoritesManager favorites = this.componentManager.getInstance(UserFavoritesManager.class);
        when(favorites.getDisplayedFavorites(MacroTestFixture.USER))
            .thenReturn(List.of(DEFAULT_SHORTCUT, MacroTestFixture.SHORTCUTS.get("git"),
                MacroTestFixture.SHORTCUTS.get("ci")));
        AppLauncherMacroParameters parameters = new AppLauncherMacroParameters();
        parameters.setSource(ShortcutListSource.PERSONAL);
        parameters.setLimit(1);

        GroupBlock block = (GroupBlock) this.macro.execute(parameters, null, this.context).get(0);

        assertEquals("personal", block.getParameter("data-app-launcher-block"));
        assertEquals("true", block.getParameter("data-app-launcher-manage"));
        assertEquals(1, countLinks(block));
        assertTrue(getWords(block).contains("git"));
    }

    @Test
    void guestSeesNothingWithThePersonalSource() throws Exception
    {
        guest();
        AppLauncherMacroParameters parameters = new AppLauncherMacroParameters();
        parameters.setSource(ShortcutListSource.PERSONAL);

        assertEquals(List.of(), this.macro.execute(parameters, null, this.context));
        verify(this.componentManager.<SkinExtension>getInstance(SkinExtension.class, "jsrx"), never()).use(any());
    }

    /**
     * Same display for everyone: no management button, and the parameters of the other sources are ignored.
     */
    @Test
    void defaultSourceDisplaysTheDefaultShortcuts() throws Exception
    {
        ShortcutCatalog catalog = this.componentManager.getInstance(ShortcutCatalog.class);
        when(catalog.getDefaultShortcuts()).thenReturn(List.of(DEFAULT_SHORTCUT));
        contributorBlock();
        AppLauncherMacroParameters parameters = new AppLauncherMacroParameters();
        parameters.setSource(ShortcutListSource.DEFAULT);
        parameters.setApps(List.of("git"));
        parameters.setLimit(0);

        GroupBlock block = (GroupBlock) this.macro.execute(parameters, null, this.context).get(0);

        assertEquals("default", block.getParameter("data-app-launcher-block"));
        assertNull(block.getParameter("data-app-launcher-manage"));
        assertEquals("true", block.getParameter("data-app-launcher-actions"));
        assertEquals(1, countLinks(block));
        SkinExtension javaScripts = this.componentManager.getInstance(SkinExtension.class, "jsrx");
        verify(javaScripts).use(AppLauncherMacro.FAVORITES_SCRIPT);
    }

    @Test
    void iconsHaveNoActionOnTheShortcuts() throws Exception
    {
        ShortcutCatalog catalog = this.componentManager.getInstance(ShortcutCatalog.class);
        when(catalog.getDefaultShortcuts()).thenReturn(List.of(DEFAULT_SHORTCUT));
        AppLauncherMacroParameters parameters = new AppLauncherMacroParameters();
        parameters.setSource(ShortcutListSource.DEFAULT);
        parameters.setDisplay(DisplayMode.ICONS);

        GroupBlock block = (GroupBlock) this.macro.execute(parameters, null, this.context).get(0);

        assertNull(block.getParameter("data-app-launcher-actions"));
        verify(this.componentManager.<SkinExtension>getInstance(SkinExtension.class, "jsrx"), never()).use(any());
    }

    @Test
    void favoritesDisplayedAsIconsKeepTheTile() throws Exception
    {
        AppLauncherMacroParameters parameters = new AppLauncherMacroParameters();
        parameters.setDisplay(DisplayMode.ICONS);

        GroupBlock block = (GroupBlock) this.macro.execute(parameters, null, this.context).get(0);

        assertEquals("true", block.getParameter("data-app-launcher-manage"));
        verify(this.componentManager.<SkinExtension>getInstance(SkinExtension.class, "jsrx"))
            .use(AppLauncherMacro.FAVORITES_SCRIPT);
    }

    private static AppLauncherMacroParameters selection()
    {
        AppLauncherMacroParameters parameters = new AppLauncherMacroParameters();
        parameters.setSource(ShortcutListSource.SELECTION);
        return parameters;
    }

    private void guest() throws Exception
    {
        DocumentAccessBridge bridge = this.componentManager.getInstance(DocumentAccessBridge.class);
        when(bridge.getCurrentUserReference()).thenReturn(null);
    }

    private int countLinks(Block block)
    {
        return block.getBlocks(new ClassBlockMatcher(LinkBlock.class), Block.Axes.DESCENDANT).size();
    }
    /**
     * Puts the macro in a page that the current user can edit.
     */
    private void contributorBlock() throws Exception
    {
        ContextualAuthorizationManager authorization =
            this.componentManager.getInstance(ContextualAuthorizationManager.class);
        when(authorization.hasAccess(Right.EDIT, MacroTestFixture.PAGE)).thenReturn(true);
        MacroBlock macroBlock = new MacroBlock(AppLauncherMacro.ID, Map.of(), false);
        this.context.setXDOM(new XDOM(List.of(macroBlock)));
        this.context.setCurrentMacroBlock(macroBlock);
    }

    private List<String> getWords(Block block)
    {
        return block.<WordBlock>getBlocks(new ClassBlockMatcher(WordBlock.class), Block.Axes.DESCENDANT).stream()
            .map(WordBlock::getWord).toList();
    }
}
