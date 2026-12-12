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
import java.util.Objects;
import java.util.Optional;
import java.util.stream.Collectors;

import org.xwiki.bridge.DocumentAccessBridge;
import org.xwiki.contrib.applauncher.Shortcut;
import org.xwiki.contrib.applauncher.ShortcutCatalog;
import org.xwiki.contrib.applauncher.ShortcutReference;
import org.xwiki.contrib.applauncher.ShortcutResolver;
import org.xwiki.contrib.applauncher.UserFavoritesManager;
import org.xwiki.localization.ContextualLocalizationManager;
import org.xwiki.model.reference.DocumentReference;
import org.xwiki.model.reference.DocumentReferenceResolver;
import org.xwiki.security.authorization.ContextualAuthorizationManager;
import org.xwiki.security.authorization.Right;
import org.xwiki.skinx.SkinExtension;
import org.xwiki.test.mockito.MockitoComponentManager;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/**
 * Simulated environment of the App Launcher macros: a small catalog, a current page and user, rights and translations.
 * <p>
 * Translations are rendered as their key followed by their parameters, for example
 * {@code applauncher.page.unavailable [2]}.
 *
 * @version $Id$
 */
public final class MacroTestFixture
{
    /**
     * The page containing the macro.
     */
    public static final DocumentReference PAGE = new DocumentReference("xwiki", "Space", "Page");

    /**
     * The current user.
     */
    public static final DocumentReference USER = new DocumentReference("xwiki", "XWiki", "alice");

    /**
     * Shortcuts that can be displayed. Any other identifier is unavailable (archived or deleted).
     */
    public static final Map<String, Shortcut> SHORTCUTS = Map.of(
        "ci", new Shortcut("ci", "CI", "Continuous integration", "dev", URI.create("https://ci.example.org"),
            Optional.of("/xwiki/bin/download/AppLauncher/Media/ci.png"), false, false),
        "git", new Shortcut("git", "git", "", "dev", URI.create("https://git.example.org/explore?sort=name&q=a"),
            Optional.empty(), false, false),
        "evil", new Shortcut("evil", "<script>alert('name')</script> & co", "<b onmouseover=\"alert(1)\">bold</b>",
            "dev", URI.create("https://example.org/a%22b?x=%3Cscript%3E"),
            Optional.of("/download/x.png\" onerror=\"alert(1)"), false, false),
        "emoji", new Shortcut("emoji", "🚀 Rocket", "", "dev", URI.create("https://rocket.example.org"),
            Optional.empty(), false, false));

    /**
     * The favorites displayed to {@link #USER}, in display order.
     */
    public static final List<String> USER_FAVORITES = List.of("ci", "evil", "git", "emoji");

    /**
     * The favorites displayed to guests, i.e. the default shortcuts.
     */
    public static final List<String> GUEST_FAVORITES = List.of("ci");

    private MacroTestFixture()
    {
    }

    /**
     * Registers the simulated components.
     *
     * @param componentManager the component manager of the test
     * @param contributor whether the current user can edit {@link #PAGE}
     * @throws Exception if a component can't be registered
     */
    public static void register(MockitoComponentManager componentManager, boolean contributor) throws Exception
    {
        register(componentManager, contributor, USER);
    }

    /**
     * Registers the simulated components.
     *
     * @param componentManager the component manager of the test
     * @param contributor whether the current user can edit {@link #PAGE}
     * @param user the current user, {@link #USER} or {@code null} for a guest
     * @throws Exception if a component can't be registered
     */
    @SuppressWarnings("unchecked")
    public static void register(MockitoComponentManager componentManager, boolean contributor,
        DocumentReference user) throws Exception
    {
        ShortcutResolver resolver = componentManager.registerMockComponent(ShortcutResolver.class);
        when(resolver.resolve(any(), any())).thenAnswer(invocation -> ((List<ShortcutReference>) invocation
            .getArgument(0)).stream().map(reference -> SHORTCUTS.get(reference.id())).filter(Objects::nonNull)
            .toList());

        DocumentAccessBridge bridge = componentManager.registerMockComponent(DocumentAccessBridge.class);
        when(bridge.getCurrentDocumentReference()).thenReturn(PAGE);
        when(bridge.getCurrentUserReference()).thenReturn(user);
        componentManager.registerMockComponent(DocumentReferenceResolver.TYPE_STRING, "current");

        ContextualAuthorizationManager authorization =
            componentManager.registerMockComponent(ContextualAuthorizationManager.class);
        when(authorization.hasAccess(Right.EDIT, PAGE)).thenReturn(contributor);

        componentManager.registerComponent(ContextualLocalizationManager.class,
            mock(ContextualLocalizationManager.class, invocation -> {
                if (!"getTranslationPlain".equals(invocation.getMethod().getName())) {
                    return null;
                }
                Object[] arguments = invocation.getArguments();
                String key = (String) arguments[0];
                if (arguments.length == 1) {
                    return key;
                }
                return key + Arrays.stream(arguments, 1, arguments.length).map(String::valueOf)
                    .collect(Collectors.joining(", ", " [", "]"));
            }));
        componentManager.registerMockComponent(SkinExtension.class, "ssrx");
        componentManager.registerMockComponent(SkinExtension.class, "jsrx");

        componentManager.registerMockComponent(ShortcutCatalog.class);

        UserFavoritesManager favoritesManager = componentManager.registerMockComponent(UserFavoritesManager.class);
        when(favoritesManager.getDisplayedFavorites(USER))
            .thenReturn(USER_FAVORITES.stream().map(SHORTCUTS::get).toList());
        when(favoritesManager.getDisplayedFavorites(null))
            .thenReturn(GUEST_FAVORITES.stream().map(SHORTCUTS::get).toList());
    }
}
