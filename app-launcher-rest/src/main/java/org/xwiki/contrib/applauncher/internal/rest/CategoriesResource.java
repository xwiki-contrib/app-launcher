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

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import javax.inject.Named;
import javax.inject.Singleton;
import javax.ws.rs.GET;
import javax.ws.rs.Path;
import javax.ws.rs.PathParam;
import javax.ws.rs.Produces;
import javax.ws.rs.core.MediaType;

import org.xwiki.component.annotation.Component;
import org.xwiki.contrib.applauncher.Category;
import org.xwiki.security.authorization.Right;

/**
 * The categories of the catalog that are not archived, sorted: {@code GET /wikis/{wikiName}/app-launcher/categories}.
 * Requires the view right on the wiki.
 *
 * @version $Id$
 * @since 1.0.0
 */
@Component
@Named("org.xwiki.contrib.applauncher.internal.rest.CategoriesResource")
@Singleton
@Path(AbstractAppLauncherResource.ROOT_PATH + "/categories")
public class CategoriesResource extends AbstractAppLauncherResource
{
    /**
     * @param wikiName the wiki of the catalog
     * @return the categories, as JSON objects
     */
    @GET
    @Produces(MediaType.APPLICATION_JSON)
    public List<Map<String, Object>> getCategories(@PathParam(WIKI_NAME) String wikiName)
    {
        return inWiki(wikiName, Right.VIEW,
            () -> getCatalog().getCategories(false).stream().map(CategoriesResource::toJSON).toList());
    }

    private static Map<String, Object> toJSON(Category category)
    {
        Map<String, Object> json = new LinkedHashMap<>();
        json.put("id", category.id());
        json.put("label", category.label());
        json.put("order", category.order());
        return json;
    }
}
