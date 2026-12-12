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

import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

import javax.inject.Inject;
import javax.inject.Named;
import javax.inject.Singleton;

import org.apache.commons.lang3.StringUtils;
import org.xwiki.bridge.DocumentAccessBridge;
import org.xwiki.component.annotation.Component;
import org.xwiki.contrib.applauncher.Shortcut;
import org.xwiki.contrib.applauncher.ShortcutListSource;
import org.xwiki.contrib.applauncher.ShortcutReference;
import org.xwiki.contrib.applauncher.ShortcutResolver;
import org.xwiki.model.reference.DocumentReference;
import org.xwiki.model.reference.DocumentReferenceResolver;
import org.xwiki.rendering.block.Block;
import org.xwiki.rendering.block.MacroBlock;
import org.xwiki.rendering.block.MetaDataBlock;
import org.xwiki.rendering.block.match.MetadataBlockMatcher;
import org.xwiki.rendering.listener.MetaData;
import org.xwiki.rendering.macro.MacroExecutionException;
import org.xwiki.rendering.transformation.MacroTransformationContext;
import org.xwiki.security.authorization.ContextualAuthorizationManager;
import org.xwiki.security.authorization.Right;

/**
 * Builds the block of the {@code selection} source of the {@link AppLauncherMacro}: the shortcuts chosen for the page,
 * with the messages reserved to contributors.
 *
 * @version $Id$
 * @since 1.0.0
 */
@Component(roles = SelectionBlockRenderer.class)
@Singleton
public class SelectionBlockRenderer
{
    private static final String APP_SOURCE = "app";

    private static final String PAGE_PREFIX = "applauncher.page.";

    @Inject
    private ShortcutResolver resolver;

    @Inject
    private AppLauncherBlockRenderer blockRenderer;

    @Inject
    private DocumentAccessBridge documentAccessBridge;

    @Inject
    @Named("current")
    private DocumentReferenceResolver<String> documentReferenceResolver;

    @Inject
    private ContextualAuthorizationManager authorization;

    /**
     * @param parameters the parameters of the macro
     * @param context the context of the execution of the macro
     * @return the App Launcher block, or an empty list if there is nothing to show
     * @throws MacroExecutionException if no layout implements the display mode
     */
    List<Block> render(AppLauncherMacroParameters parameters, MacroTransformationContext context)
        throws MacroExecutionException
    {
        List<ShortcutReference> references = getReferences(parameters.getApps());
        List<Shortcut> shortcuts =
            this.resolver.resolve(references, this.documentAccessBridge.getCurrentUserReference());

        DocumentReference source = getSourceDocument(context);
        List<Block> messages = List.of();
        if (source != null && this.authorization.hasAccess(Right.EDIT, source)) {
            int unavailableCount = references.size() - shortcuts.size();
            if (references.isEmpty()) {
                messages = List.of(this.blockRenderer.createMessage("infomessage", PAGE_PREFIX + "empty"));
            } else if (unavailableCount > 0) {
                messages = List.of(this.blockRenderer.createMessage("warningmessage", PAGE_PREFIX + "unavailable",
                    unavailableCount));
            }
        }
        return this.blockRenderer.render(ShortcutListSource.SELECTION.getHint(), parameters.getDisplay(),
            parameters.getTitle(), shortcuts, messages);
    }

    private List<ShortcutReference> getReferences(List<String> apps)
    {
        Set<ShortcutReference> references = new LinkedHashSet<>();
        if (apps != null) {
            for (String app : apps) {
                try {
                    references.add(new ShortcutReference(APP_SOURCE, StringUtils.trimToEmpty(app)));
                } catch (IllegalArgumentException e) {
                    // Not a catalog identifier (typed by hand in the wiki syntax): nothing to display.
                }
            }
        }
        return List.copyOf(references);
    }

    /**
     * @return the document containing the macro, {@code null} if unknown
     */
    private DocumentReference getSourceDocument(MacroTransformationContext context)
    {
        DocumentReference document = null;
        MacroBlock macroBlock = context.getCurrentMacroBlock();
        if (macroBlock != null) {
            MetaDataBlock source =
                macroBlock.getFirstBlock(new MetadataBlockMatcher(MetaData.SOURCE), Block.Axes.ANCESTOR);
            if (source != null) {
                document = this.documentReferenceResolver
                    .resolve((String) source.getMetaData().getMetaData(MetaData.SOURCE));
            }
        }
        return document != null ? document : this.documentAccessBridge.getCurrentDocumentReference();
    }
}
