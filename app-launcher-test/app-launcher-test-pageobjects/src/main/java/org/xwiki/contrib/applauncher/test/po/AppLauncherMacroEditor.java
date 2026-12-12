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
import org.xwiki.ckeditor.test.po.CKEditor;
import org.xwiki.ckeditor.test.po.MacroDialogEditModal;
import org.xwiki.ckeditor.test.po.MacroDialogSelectModal;
import org.xwiki.test.ui.po.BaseElement;
import org.xwiki.test.ui.po.editor.EditPage;

/**
 * The App Launcher macro in the WYSIWYG editor.
 *
 * @version $Id$
 */
public class AppLauncherMacroEditor extends BaseElement
{
    /**
     * Waits for the WYSIWYG editor of the current page.
     */
    public AppLauncherMacroEditor()
    {
        new CKEditor("content").waitToLoad();
    }

    /**
     * @return the window of the parameters of a new App Launcher macro
     */
    public MacroDialogEditModal insertMacro()
    {
        getDriver().executeScript("CKEDITOR.instances.content.execCommand('xwiki-macro')");
        MacroDialogSelectModal select = new MacroDialogSelectModal().waitUntilReady();
        select.filterByText("App Launcher", 1);
        // MacroDialogSelectModal#clickSelect looks for the button of another window in 18.0.0.
        By button = By.cssSelector(".modal.in .modal-footer .btn-primary");
        getDriver().waitUntilElementIsEnabled(getDriver().findElement(button));
        getDriver().findElement(button).click();
        return new MacroDialogEditModal().waitUntilReady();
    }

    /**
     * @return the window of the parameters of the first macro of the page
     */
    public MacroDialogEditModal editMacro()
    {
        getDriver().executeScript("var editor = CKEDITOR.instances.content;"
            + "Object.values(editor.widgets.instances)[0].focus(); editor.execCommand('xwiki-macro');");
        return new MacroDialogEditModal().waitUntilReady();
    }

    /**
     * @param source the value of the source parameter
     */
    public void selectSource(String source)
    {
        String option = "[class*=-editor-modal] select[name='source'] option[value='" + source + "' i]";
        getDriver().findElement(By.cssSelector(option))
            .click();
    }

    /**
     * Checks or unchecks a shortcut in the picker of the window.
     *
     * @param id the identifier of the shortcut
     */
    public void toggleShortcut(String id)
    {
        By checkbox = By.cssSelector(".app-launcher-picker-catalog input[data-app-launcher-id='" + id + "']");
        By toggleAll = By.cssSelector(".app-launcher-picker-toggle-all");
        getDriver().waitUntilElementIsVisible(toggleAll);
        getDriver().waitUntilCondition(driver -> !getDriver().findElementsWithoutWaiting(checkbox).isEmpty());
        // The categories are closed at first.
        if (!getDriver().findElement(checkbox).isDisplayed()) {
            getDriver().findElement(toggleAll).click();
        }
        getDriver().waitUntilElementIsVisible(checkbox);
        getDriver().findElement(checkbox).click();
    }

    /**
     * @return whether the window offers to choose applications
     */
    public boolean isShortcutPickerDisplayed()
    {
        return getDriver().findElement(By.cssSelector("[class*=-editor-modal] .app-launcher-picker")).isDisplayed();
    }

    /**
     * Saves the page and leaves the editor.
     */
    public void saveAndView()
    {
        new EditPage().clickSaveAndView();
    }
}
