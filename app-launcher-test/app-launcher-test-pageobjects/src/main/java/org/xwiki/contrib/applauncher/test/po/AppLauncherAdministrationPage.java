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
package org.xwiki.contrib.applauncher.test.po;

import org.openqa.selenium.By;
import org.openqa.selenium.WebElement;
import org.xwiki.test.ui.po.ViewPage;

/**
 * The forms and tables of the App Launcher section of the wiki administration.
 *
 * @version $Id$
 */
public class AppLauncherAdministrationPage extends ViewPage
{
    private static final String ATTRIBUTE_END = "']";

    private static final String SECTION = "editor=globaladmin&section=AppLauncher";

    /**
     * Opens the App Launcher section of the administration.
     *
     * @param query additional query string, for example to open a form
     * @return the opened page
     */
    public static AppLauncherAdministrationPage gotoPage(String query)
    {
        getUtil().gotoPage("XWiki", "XWikiPreferences", "admin", SECTION + query);
        return new AppLauncherAdministrationPage();
    }

    /**
     * @param name the name of a field of the form
     * @param value the value typed in the field
     */
    public void type(String name, String value)
    {
        WebElement field = getField(name);
        field.clear();
        field.sendKeys(value);
    }

    /**
     * @param path the path of the file, as seen by the browser
     */
    public void attachLogo(String path)
    {
        getField("logo").sendKeys(path);
    }

    /**
     * @param value the identifier of the category to select
     */
    public void selectCategory(String value)
    {
        getField("category").findElement(By.cssSelector("option[value='" + value + ATTRIBUTE_END)).click();
    }

    /**
     * @param name the name of a checkbox of the form, which is clicked
     */
    public void toggle(String name)
    {
        getField(name).click();
    }

    /**
     * Saves the form and waits for the confirmation.
     */
    public void save()
    {
        getDriver().findElement(By.cssSelector(".app-launcher-admin-form input[type='submit']")).click();
        getDriver().waitUntilElementIsVisible(By.cssSelector(".box.successmessage"));
    }

    /**
     * Archives a shortcut from the table, confirms and waits for the shortcut to leave the table.
     *
     * @param id the identifier of the shortcut
     */
    public void archiveShortcut(String id)
    {
        By action = By.cssSelector(".app-launcher-admin-action[data-app-launcher-action='archive']"
            + "[data-app-launcher-type='shortcut'][data-app-launcher-id='" + id + ATTRIBUTE_END);
        getDriver().waitUntilElementIsVisible(action);
        getDriver().findElement(action).click();
        By confirm = By.cssSelector("#app-launcher-admin-confirm .app-launcher-admin-confirm-yes");
        getDriver().waitUntilElementIsVisible(confirm);
        getDriver().findElement(confirm).click();
        getDriver().waitUntilCondition(driver -> getDriver().findElementsWithoutWaiting(action).isEmpty());
    }

    private WebElement getField(String name)
    {
        return getDriver().findElement(By.cssSelector(".app-launcher-admin-form [name='" + name + ATTRIBUTE_END));
    }
}
