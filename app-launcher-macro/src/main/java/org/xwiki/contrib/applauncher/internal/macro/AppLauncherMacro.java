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

import java.util.List;
import java.util.Set;

import javax.inject.Inject;
import javax.inject.Named;
import javax.inject.Singleton;

import org.xwiki.component.annotation.Component;
import org.xwiki.contrib.applauncher.ShortcutCatalog;
import org.xwiki.contrib.applauncher.ShortcutListSource;
import org.xwiki.rendering.block.Block;
import org.xwiki.rendering.macro.AbstractMacro;
import org.xwiki.rendering.macro.MacroExecutionException;
import org.xwiki.rendering.transformation.MacroTransformationContext;

/**
 * Displays App Launcher shortcuts, chosen by the {@code source} parameter.
 * <p>
 * The {@code favorites}, {@code personal} and {@code default} sources depend on the user viewing the page, wherever the
 * macro is placed. With {@code favorites} and {@code personal}, authenticated users get a "Manage" button, added by
 * {@code app-launcher/favorites.js}; for them the block is displayed even when empty, so that it can be managed.
 * <p>
 * The {@code selection} source displays the shortcuts chosen for the page, identical for every reader. Shortcuts that
 * are archived or no longer exist are ignored. Users allowed to edit the page containing the macro (contributors) are
 * told when the block is empty or when some of its shortcuts are no longer available. The selection is changed in
 * the editor, with the parameters of the macro.
 *
 * @version $Id$
 * @since 1.0.0
 */
@Component
@Named(AppLauncherMacro.ID)
@Singleton
public class AppLauncherMacro extends AbstractMacro<AppLauncherMacroParameters>
{
    /**
     * The identifier of the macro.
     */
    public static final String ID = "app-launcher";

    /**
     * The script of the actions of the shortcuts and of the favorites blocks, loaded from the JAR.
     */
    static final String FAVORITES_SCRIPT = "app-launcher/favorites.js";

    @Inject
    private ShortcutCatalog catalog;

    @Inject
    private AppLauncherBlockRenderer blockRenderer;

    @Inject
    private FavoritesBlockRenderer favoritesRenderer;

    @Inject
    private SelectionBlockRenderer selectionRenderer;

    /**
     * Creates the macro.
     */
    public AppLauncherMacro()
    {
        super("App Launcher", "Displays shortcuts to web applications.", AppLauncherMacroParameters.class);
        setDefaultCategories(Set.of(DEFAULT_CATEGORY_NAVIGATION));
    }

    @Override
    public boolean supportsInlineMode()
    {
        return false;
    }

    @Override
    public List<Block> execute(AppLauncherMacroParameters parameters, String content,
        MacroTransformationContext context) throws MacroExecutionException
    {
        ShortcutListSource source =
            parameters.getSource() == null ? ShortcutListSource.FAVORITES : parameters.getSource();
        return switch (source) {
            case FAVORITES, PERSONAL -> this.favoritesRenderer.render(source, parameters);
            case DEFAULT -> this.blockRenderer.render(source.getHint(), parameters.getDisplay(), parameters.getTitle(),
                this.catalog.getDefaultShortcuts(), List.of());
            case SELECTION -> this.selectionRenderer.render(parameters, context);
        };
    }
}
