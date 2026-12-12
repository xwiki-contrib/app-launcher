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

import java.util.List;

import org.openqa.selenium.By;
import org.openqa.selenium.StaleElementReferenceException;
import org.xwiki.test.ui.po.BaseElement;

/**
 * The App Launcher blocks of the current page, including the "My applications" view of the Applications page.
 *
 * @version $Id$
 */
public class AppLauncherBlock extends BaseElement
{
    private static final String MANAGE_LINK = ".app-launcher-block a.app-launcher-manage";

    private static final String CARD = ".app-launcher-block .app-launcher-card[data-app-launcher-id]";

    private static final String ID_ATTRIBUTE = "data-app-launcher-id";

    private static final String WITH_ID = "[" + ID_ATTRIBUTE + "='";

    private static final String ATTRIBUTE_END = "']";

    private static final String STAR = ".app-launcher-star";

    private static final String MINE = ".app-launcher-page-mine ";

    /**
     * @return the identifiers of the displayed shortcuts, in order
     */
    public List<String> getShortcutIds()
    {
        return getDriver().findElementsWithoutWaiting(By.cssSelector(CARD)).stream()
            .map(card -> card.getAttribute(ID_ATTRIBUTE)).toList();
    }

    /**
     * Waits until the block displays the given shortcuts, in this order.
     *
     * @param ids the expected identifiers
     */
    public void waitForShortcutIds(String... ids)
    {
        getDriver().waitUntilCondition(driver -> {
            try {
                return getShortcutIds().equals(List.of(ids));
            } catch (StaleElementReferenceException e) {
                // The block was redrawn while its cards were read: try again.
                return false;
            }
        });
    }

    /**
     * @param id the identifier of a displayed shortcut
     * @return whether the shortcut is displayed with its logo
     */
    public boolean hasLogo(String id)
    {
        return !getDriver().findElementsWithoutWaiting(
            By.cssSelector(CARD + WITH_ID + id + "'] img.app-launcher-card-icon")).isEmpty();
    }

    /**
     * @return whether the block links to the management of the applications of the user
     */
    public boolean canManage()
    {
        return !getDriver().findElementsWithoutWaiting(By.cssSelector(MANAGE_LINK)).isEmpty();
    }

    /**
     * @return whether the management tile is underlined, as a link of the content would be
     */
    public boolean isManageTileUnderlined()
    {
        return getDriver().findElement(By.cssSelector(MANAGE_LINK)).getCssValue("text-decoration-line")
            .contains("underline");
    }

    /**
     * Follows the link of the block to the "My applications" view of the Applications page.
     */
    public void openManager()
    {
        By tile = By.cssSelector(MANAGE_LINK);
        getDriver().waitUntilElementIsVisible(tile);
        getDriver().findElement(tile).click();
        getDriver().waitUntilElementIsVisible(By.cssSelector(MINE));
    }

    /**
     * Adds or removes a shortcut from the applications of the user, with its star on the Applications page, opened on
     * all the applications.
     *
     * @param id the identifier of the shortcut
     */
    public void toggleStar(String id)
    {
        By star = By.cssSelector(STAR + WITH_ID + id + ATTRIBUTE_END);
        getDriver().waitUntilElementIsVisible(star);
        getDriver().findElement(star).click();
        getDriver().waitUntilCondition(driver -> !getDriver().findElementsWithoutWaiting(
            By.cssSelector(STAR + WITH_ID + id + "'][data-app-launcher-state='remove']"))
            .isEmpty());
    }

    /**
     * Moves a shortcut of the "My applications" view one place before.
     *
     * @param id the identifier of the shortcut
     */
    public void moveBefore(String id)
    {
        getDriver().findElement(By.cssSelector(MINE + WITH_ID + id + "'] .app-launcher-move-before"))
            .click();
    }

    /**
     * Waits until the order of the "My applications" view is saved.
     */
    public void waitForSavedOrder()
    {
        getDriver().waitUntilElementIsVisible(By.cssSelector(".xnotification-done"));
    }

    /**
     * Waits until the "My applications" view lists the given shortcuts, in this order.
     *
     * @param ids the expected identifiers
     */
    public void waitForMineIds(String... ids)
    {
        waitForIds(MINE, ids);
    }

    private void waitForIds(String container, String... ids)
    {
        getDriver().waitUntilCondition(driver -> {
            try {
                return getDriver().findElementsWithoutWaiting(By.cssSelector(container + "li[data-app-launcher-id]"))
                    .stream().map(card -> card.getAttribute(ID_ATTRIBUTE)).toList().equals(List.of(ids));
            } catch (StaleElementReferenceException e) {
                return false;
            }
        });
    }

    /**
     * Selects a tab or a category of the Applications page.
     *
     * @param filter {@code all}, {@code mine} or {@code category:<id>}
     */
    public void selectFilter(String filter)
    {
        By button = By.cssSelector("button.app-launcher-page-filter[data-filter='" + filter + ATTRIBUTE_END);
        getDriver().waitUntilElementIsVisible(button);
        getDriver().findElement(button).click();
    }

    /**
     * Waits until the group of recommended applications of the Applications page lists the given shortcuts.
     *
     * @param ids the expected identifiers
     */
    public void waitForRecommendedIds(String... ids)
    {
        waitForIds(".app-launcher-page-recommended ", ids);
    }
}
