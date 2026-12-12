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

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Optional;

import javax.inject.Inject;
import javax.inject.Named;
import javax.inject.Provider;
import javax.inject.Singleton;

import org.slf4j.Logger;
import org.xwiki.component.annotation.Component;
import org.xwiki.component.manager.ComponentLookupException;
import org.xwiki.component.manager.ComponentManager;
import org.xwiki.contrib.applauncher.Shortcut;
import org.xwiki.contrib.applauncher.ShortcutReference;
import org.xwiki.contrib.applauncher.ShortcutResolver;
import org.xwiki.contrib.applauncher.ShortcutSource;
import org.xwiki.model.reference.DocumentReference;

/**
 * Resolves shortcut references with the {@link ShortcutSource} component whose hint is the source of each reference.
 *
 * @version $Id$
 * @since 1.0.0
 */
@Component
@Singleton
public class DefaultShortcutResolver implements ShortcutResolver
{
    @Inject
    @Named("context")
    private Provider<ComponentManager> componentManagerProvider;

    @Inject
    private Logger logger;

    @Override
    public List<Shortcut> resolve(List<ShortcutReference> references, DocumentReference user)
    {
        List<Shortcut> shortcuts = new ArrayList<>(references.size());
        for (ShortcutReference reference : new LinkedHashSet<>(references)) {
            resolve(reference, user).ifPresent(shortcuts::add);
        }
        return shortcuts;
    }

    private Optional<Shortcut> resolve(ShortcutReference reference, DocumentReference user)
    {
        ComponentManager componentManager = this.componentManagerProvider.get();
        if (!componentManager.hasComponent(ShortcutSource.class, reference.source())) {
            this.logger.debug("Ignoring the shortcut reference [{}]: unknown source.", reference);
            return Optional.empty();
        }
        try {
            ShortcutSource source = componentManager.getInstance(ShortcutSource.class, reference.source());
            return source.resolve(reference.id(), user);
        } catch (ComponentLookupException e) {
            this.logger.warn("Failed to get the shortcut source [{}]. Root cause: [{}]", reference.source(),
                e.getMessage());
            return Optional.empty();
        }
    }
}
