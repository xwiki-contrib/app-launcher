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

import java.util.List;
import java.util.Optional;

import javax.inject.Named;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.RegisterExtension;
import org.xwiki.component.manager.ComponentLookupException;
import org.xwiki.component.manager.ComponentManager;
import org.xwiki.contrib.applauncher.Shortcut;
import org.xwiki.contrib.applauncher.ShortcutReference;
import org.xwiki.contrib.applauncher.ShortcutSource;
import org.xwiki.model.reference.DocumentReference;
import org.xwiki.test.LogLevel;
import org.xwiki.test.junit5.LogCaptureExtension;
import org.xwiki.test.junit5.mockito.ComponentTest;
import org.xwiki.test.junit5.mockito.InjectMockComponents;
import org.xwiki.test.junit5.mockito.MockComponent;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/**
 * Unit tests for {@link DefaultShortcutResolver}.
 *
 * @version $Id$
 */
@ComponentTest
class DefaultShortcutResolverTest
{
    private static final DocumentReference USER = new DocumentReference("xwiki", "XWiki", "alice");

    private static final Shortcut CI = CatalogSnapshotTest.shortcut("ci", "CI", "dev", false, false);

    private static final Shortcut GIT = CatalogSnapshotTest.shortcut("git", "Git", "dev", false, false);

    @InjectMockComponents
    private DefaultShortcutResolver resolver;

    @MockComponent
    @Named("context")
    private ComponentManager contextComponentManager;

    @RegisterExtension
    private LogCaptureExtension logCapture = new LogCaptureExtension(LogLevel.WARN);

    private final ShortcutSource appSource = mock(ShortcutSource.class);

    @BeforeEach
    void setUp() throws Exception
    {
        when(this.contextComponentManager.hasComponent(ShortcutSource.class, "app")).thenReturn(true);
        when(this.contextComponentManager.getInstance(ShortcutSource.class, "app")).thenReturn(this.appSource);
        when(this.appSource.resolve("ci", USER)).thenReturn(Optional.of(CI));
        when(this.appSource.resolve("git", USER)).thenReturn(Optional.of(GIT));
        when(this.appSource.resolve("legacy", USER)).thenReturn(Optional.empty());
    }

    @Test
    void resolvesInOrderIgnoringDuplicatesAndUnavailableShortcuts()
    {
        List<ShortcutReference> references = List.of(ref("app:git"), ref("app:legacy"), ref("perso:3"),
            ref("app:ci"), ref("app:git"));

        assertEquals(List.of(GIT, CI), this.resolver.resolve(references, USER));
    }

    @Test
    void resolvesNothing()
    {
        assertEquals(List.of(), this.resolver.resolve(List.of(), USER));
    }

    @Test
    void ignoresSourceThatCannotBeLoaded() throws Exception
    {
        when(this.contextComponentManager.getInstance(ShortcutSource.class, "app"))
            .thenThrow(new ComponentLookupException("Broken source"));

        assertEquals(List.of(), this.resolver.resolve(List.of(ref("app:ci")), USER));
        assertEquals("Failed to get the shortcut source [app]. Root cause: [Broken source]",
            this.logCapture.getMessage(0));
    }

    private static ShortcutReference ref(String value)
    {
        return ShortcutReference.parse(value);
    }
}
