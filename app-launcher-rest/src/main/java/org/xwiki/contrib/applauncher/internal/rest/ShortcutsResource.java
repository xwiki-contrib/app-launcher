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
package org.xwiki.contrib.applauncher.internal.rest;

import java.util.List;
import java.util.Map;

import javax.inject.Named;
import javax.inject.Singleton;
import javax.ws.rs.DefaultValue;
import javax.ws.rs.GET;
import javax.ws.rs.Path;
import javax.ws.rs.PathParam;
import javax.ws.rs.Produces;
import javax.ws.rs.QueryParam;
import javax.ws.rs.core.MediaType;

import org.xwiki.component.annotation.Component;
import org.xwiki.security.authorization.Right;

/**
 * The shortcuts of the catalog, in catalog order: {@code GET /wikis/{wikiName}/app-launcher/shortcuts}.
 * <p>
 * Requires the view right on the wiki; archived shortcuts ({@code includeArchived=true}) are reserved to the
 * administrators of the wiki.
 *
 * @version $Id$
 * @since 1.0.0
 */
@Component
@Named("org.xwiki.contrib.applauncher.internal.rest.ShortcutsResource")
@Singleton
@Path(AbstractAppLauncherResource.ROOT_PATH + "/shortcuts")
public class ShortcutsResource extends AbstractAppLauncherResource
{
    /**
     * @param wikiName the wiki of the catalog
     * @param includeArchived whether to include archived shortcuts
     * @return the shortcuts, as JSON objects
     */
    @GET
    @Produces(MediaType.APPLICATION_JSON)
    public List<Map<String, Object>> getShortcuts(@PathParam(WIKI_NAME) String wikiName,
        @QueryParam("includeArchived") @DefaultValue("false") boolean includeArchived)
    {
        return inWiki(wikiName, Right.VIEW, () -> {
            if (includeArchived) {
                checkRight(Right.ADMIN, wikiName);
            }
            return toJSON(getCatalog().getShortcuts(includeArchived));
        });
    }
}
