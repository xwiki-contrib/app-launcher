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
/*
 * Actions of the App Launcher blocks:
 * - on the blocks marked by the server (data-app-launcher-actions, i.e. cards and bar), an information button opening a
 *   window and, for an authenticated user, a star adding or removing the shortcut from the favorites;
 * - at the end of the favorites and personal blocks of an authenticated user, a "Manage my applications" tile linking
 *   to the Applications page, opened on the favorites.
 * The favorites are also published to the page scripts by the event app-launcher:favorites (detail: their ids), and
 * a page script asks to save a new order with the event app-launcher:reorder (detail: the ids in the new order).
 * Every change is saved immediately with PUT /favorites; the response, i.e. the favorites to display, refreshes the
 * stars and every favorites block of the page. On error, the last saved favorites are kept.
 *
 * The CSRF token is added to the request by XWiki's own script. Data is always inserted
 * as text (textContent, setAttribute), never as markup.
 */
require(['jquery'], function($) {
  'use strict';

  const BLOCK_SELECTOR = ['favorites', 'personal']
    .map(source => '.app-launcher-block[data-app-launcher-block="' + source + '"][data-app-launcher-manage="true"]').join();
  const ACTIONS_SELECTOR = '.app-launcher-block[data-app-launcher-actions="true"]';
  const ANY_SELECTOR = ACTIONS_SELECTOR + ',' + BLOCK_SELECTOR;
  const REST_URL = XWiki.contextPath + '/rest/wikis/' + encodeURIComponent(XWiki.currentWiki) + '/app-launcher';
  const APP_PREFIX = 'app:';
  // Must match CardsShortcutLayout.INITIAL_COLOR_COUNT and app-launcher.css.
  const INITIAL_COLOR_COUNT = 8;

  let l10n = {user: {}};
  // The labels of the star and of the information window.
  let labels = {};
  // The favorites of the user by id, null until loaded.
  let favorites = null;
  let favoritesRequest = null;
  let infoDialog = null;
  let infoOpener = null;
  // The shortcut displayed in the information window.
  let infoShortcut = null;
  let saveQueue = Promise.resolve();
  let pendingOrders = 0;

  function translate(key, ...parameters) {
    const template = l10n.user[key] === undefined ? key : l10n.user[key];
    return String(template).replace(/\{(\d+)\}/g,
      (match, index) => parameters[index] === undefined ? match : String(parameters[index]));
  }

  function createElement(tagName, attributes, text) {
    const element = document.createElement(tagName);
    Object.entries(attributes || {}).forEach(([name, value]) => element.setAttribute(name, value));
    if (text !== undefined) {
      element.textContent = text;
    }
    return element;
  }

  // Same as Java's String#hashCode(), so that an initial has the same color as the one rendered by the server.
  function hashCode(text) {
    let hash = 0;
    for (let i = 0; i < text.length; i++) {
      hash = (Math.imul(31, hash) + text.charCodeAt(i)) | 0;
    }
    return hash;
  }

  function label(key) {
    return labels[key] === undefined ? key : labels[key];
  }

  function toIds(shortcuts) {
    return shortcuts.map(shortcut => shortcut.id);
  }

  function requestJSON(method, body, path) {
    const options = {method: method, credentials: 'same-origin', headers: {'Accept': 'application/json'}};
    if (body !== undefined) {
      options.headers['Content-Type'] = 'application/json';
      options.body = JSON.stringify(body);
    }
    return fetch(REST_URL + (path || '/favorites'), options).then(response => {
      if (!response.ok) {
        throw new Error('Unexpected response status: ' + response.status);
      }
      return response.json();
    });
  }

  /*
   * Display of the blocks: same markup as AbstractShortcutLayout and AppLauncherBlockRenderer.
   */

  function createIcon(shortcut) {
    if (shortcut.iconUrl) {
      return createElement('img', {src: shortcut.iconUrl, 'class': 'app-launcher-card-icon', alt: ''});
    }
    const name = shortcut.name.trim() || shortcut.id;
    const colorIndex = ((hashCode(shortcut.id) % INITIAL_COLOR_COUNT) + INITIAL_COLOR_COUNT) % INITIAL_COLOR_COUNT;
    return createElement('span', {
      'class': 'app-launcher-card-icon app-launcher-initial app-launcher-initial-' + colorIndex,
      'aria-hidden': 'true'
    }, String.fromCodePoint(name.codePointAt(0)).toUpperCase());
  }

  function createCard(shortcut, icons) {
    const link = createElement('a', {
      'class': 'app-launcher-card-link',
      target: '_blank',
      rel: 'noopener noreferrer'
    });
    // The server only accepts http and https URLs: check again rather than trusting the response.
    if (/^https?:\/\//i.test(shortcut.url)) {
      link.setAttribute('href', shortcut.url);
    }
    const tooltip = icons ? shortcut.name : shortcut.description;
    if (tooltip && tooltip.trim()) {
      link.setAttribute('title', tooltip);
    }
    link.append(createIcon(shortcut), createElement('span', {'class': 'app-launcher-card-name'}, shortcut.name));
    link.append(createElement('span', {'class': 'sr-only'}, translate('newWindow')));
    const wrapper = createElement('span', {'class': 'wikiexternallink'});
    wrapper.append(link);
    const card = createElement('li', {'class': 'app-launcher-card', 'data-app-launcher-id': shortcut.id});
    card.append(wrapper);
    return card;
  }

  /*
   * Star and information buttons.
   */

  function getStarState(id) {
    const favorite = favorites.get(id);
    if (!favorite) {
      return {symbol: '\u2606', label: label('actions.add'), name: 'add'};
    }
    return favorite.byDefault ? {symbol: '\u2605', label: label('actions.mandatory'), name: 'mandatory'}
      : {symbol: '\u2605', label: label('actions.remove'), name: 'remove'};
  }

  function updateStar(star) {
    const state = getStarState(star.dataset.appLauncherId);
    star.textContent = state.symbol;
    star.setAttribute('title', state.label);
    star.setAttribute('aria-label', state.label + ' \u2013 ' + star.dataset.appLauncherName);
    star.dataset.appLauncherState = state.name;
    // Kept focusable, so that the reason why it is inactive can be read.
    if (state.name === 'mandatory') {
      star.setAttribute('aria-disabled', 'true');
    } else {
      star.removeAttribute('aria-disabled');
    }
    star.hidden = false;
  }

  function updateStars() {
    document.querySelectorAll('.app-launcher-star').forEach(updateStar);
  }

  // Tells the page scripts (the Applications page) which shortcuts are the favorites of the user.
  function publishFavorites() {
    document.dispatchEvent(new CustomEvent('app-launcher:favorites', {detail: Array.from(favorites.keys())}));
  }

  function setFavorites(shortcuts) {
    favorites = new Map(shortcuts.map(shortcut => [shortcut.id, shortcut]));
    updateStars();
    publishFavorites();
    updateBlocks(shortcuts);
    updateInfoButton();
  }

  function loadFavorites() {
    if (!favoritesRequest) {
      favoritesRequest = requestJSON('GET').then(shortcuts => {
        favorites = new Map(shortcuts.map(shortcut => [shortcut.id, shortcut]));
        updateStars();
        publishFavorites();
      }).catch(() => {
        // The stars stay hidden: try again with the next block.
        favoritesRequest = null;
      });
    }
    return favoritesRequest;
  }

  function notify(key, type) {
    if (infoDialog && infoDialog.open) {
      infoDialog.querySelector('.app-launcher-dialog-status').textContent = label(key);
    } else if (XWiki.widgets && XWiki.widgets.Notification) {
      new XWiki.widgets.Notification(label(key), type);
    }
  }

  // Reads the favorites again before saving, so that a change made elsewhere is not lost.
  function toggleFavorite(id) {
    // Decided on click: a save still running must not turn an addition into a removal.
    const add = !favorites.has(id);
    saveQueue = saveQueue.then(() => requestJSON('GET')).then(current => {
      const ids = toIds(current);
      const others = ids.filter(other => other !== id);
      const next = add ? others.concat(id) : others;
      return requestJSON('PUT', {shortcuts: next.map(other => APP_PREFIX + other)});
    }).then(shortcuts => {
      setFavorites(shortcuts);
      notify('user.saved', 'done');
    }).catch(() => notify('user.saveError', 'error'));
  }

  // Saves the order chosen in the page. Only the answer to the last move is displayed, so that the cards don't jump
  // back while several moves are being saved.
  function saveOrder(ids) {
    pendingOrders++;
    saveQueue = saveQueue.then(() => requestJSON('PUT', {shortcuts: ids.map(id => APP_PREFIX + id)}))
      .then(shortcuts => {
        if (--pendingOrders === 0) {
          setFavorites(shortcuts);
          notify('user.saved', 'done');
        }
      }).catch(() => {
        pendingOrders--;
        // Puts the page back to the last known order.
        if (favorites) {
          publishFavorites();
        }
        notify('user.saveError', 'error');
      });
  }

  function createButtons(block, card) {
    const id = card.dataset.appLauncherId;
    const name = card.querySelector('.app-launcher-card-name').textContent;
    const buttons = createElement('span', {'class': 'app-launcher-card-buttons'});
    const information = createElement('button', {
      type: 'button',
      'class': 'app-launcher-card-button app-launcher-info',
      'aria-haspopup': 'dialog',
      title: label('actions.information'),
      'aria-label': label('actions.information') + ' \u2013 ' + name
    }, 'i');
    information.addEventListener('click', () => openInformation(information, block, id));
    buttons.append(information);
    if (block.dataset.appLauncherUser) {
      const star = createElement('button', {
        type: 'button',
        'class': 'app-launcher-card-button app-launcher-star',
        'data-app-launcher-id': id,
        'data-app-launcher-name': name
      });
      star.hidden = true;
      star.addEventListener('click', () => {
        if (star.dataset.appLauncherState !== 'mandatory') {
          toggleFavorite(id);
        }
      });
      if (favorites) {
        updateStar(star);
      }
      buttons.append(star);
    }
    card.append(buttons);
  }

  function addButtons(block) {
    if (block.matches(ACTIONS_SELECTOR)) {
      block.querySelectorAll('.app-launcher-card[data-app-launcher-id]').forEach(card => {
        if (!card.querySelector('.app-launcher-card-buttons')) {
          createButtons(block, card);
        }
      });
    }
  }

  /*
   * Information window.
   */

  function updateInfoButton() {
    if (!infoDialog || !infoShortcut) {
      return;
    }
    const button = infoDialog.querySelector('.app-launcher-info-toggle');
    // No button for a guest nor for a mandatory shortcut.
    button.hidden = !infoDialog.dataset.appLauncherUser || !favorites || infoShortcut.byDefault;
    if (!button.hidden) {
      button.textContent = label(favorites.has(infoShortcut.id) ? 'actions.remove' : 'actions.add');
    }
  }

  function createInfoDialog() {
    const titleId = 'app-launcher-info-title';
    infoDialog = createElement('dialog', {'class': 'app-launcher-dialog app-launcher-info-dialog',
      'aria-labelledby': titleId});
    const header = createElement('div', {'class': 'app-launcher-dialog-header'});
    header.append(createElement('span', {'class': 'app-launcher-info-icon'}), createElement('h2', {id: titleId}));
    const body = createElement('div', {'class': 'app-launcher-dialog-body'});
    const footer = createElement('div', {'class': 'app-launcher-dialog-footer'});
    const buttons = createElement('div', {'class': 'app-launcher-dialog-buttons'});
    const toggle = createElement('button', {type: 'button', 'class': 'btn btn-default app-launcher-info-toggle'});
    const close = createElement('button', {type: 'button', 'class': 'btn btn-primary'}, label('user.close'));
    toggle.addEventListener('click', () => toggleFavorite(infoShortcut.id));
    close.addEventListener('click', () => infoDialog.close());
    buttons.append(toggle, close);
    footer.append(createElement('p', {'class': 'app-launcher-dialog-status', role: 'status', 'aria-live': 'polite'}),
      buttons);
    infoDialog.append(header, body, footer);
    closeOnEscape(infoDialog);
    infoDialog.addEventListener('close', () => {
      // A favorites block may have been rebuilt: the button which opened the window is then gone.
      if (infoOpener && infoOpener.button.isConnected) {
        infoOpener.button.focus();
      } else if (infoOpener) {
        focusBlock(infoOpener.block, infoOpener.id, '.app-launcher-info');
      }
    });
    document.body.append(infoDialog);
  }

  function fillInformation(shortcut, categories) {
    infoDialog.querySelector('h2').textContent = shortcut.name;
    infoDialog.querySelector('.app-launcher-info-icon').replaceChildren(createIcon(shortcut));
    const list = createElement('dl', {'class': 'app-launcher-info-list'});
    const link = createElement('a', {target: '_blank', rel: 'noopener noreferrer'}, shortcut.url);
    if (/^https?:\/\//i.test(shortcut.url)) {
      link.setAttribute('href', shortcut.url);
    }
    link.append(createElement('span', {'class': 'sr-only'}, ' ' + label('shortcut.newWindow')));
    const category = categories.find(other => other.id === shortcut.category);
    [['actions.url', link], ['actions.description', shortcut.description],
      ['actions.category', category ? category.label : shortcut.category]].forEach(([key, value]) => {
      if (value) {
        const definition = createElement('dd');
        definition.append(value);
        list.append(createElement('dt', {}, label(key)), definition);
      }
    });
    // The badges of the tile: the "New" badge takes the place of the label on the tile, here both are shown.
    const badges = [];
    if (shortcut.isNew === true) {
      badges.push(createElement('span', {'class': 'app-launcher-badge app-launcher-badge-new'}, label('actions.new')));
    }
    if (shortcut.label) {
      badges.push(createElement('span', {'class': 'app-launcher-badge app-launcher-badge-label'}, shortcut.label));
    }
    if (badges.length) {
      const definition = createElement('dd', {'class': 'app-launcher-info-badges'});
      badges.forEach((badge, index) => definition.append(...(index ? [' ', badge] : [badge])));
      list.append(createElement('dt', {}, label('actions.labels')), definition);
    }
    infoDialog.querySelector('.app-launcher-dialog-body').replaceChildren(list);
  }

  function openInformation(button, block, id) {
    infoOpener = {button: button, block: block, id: id};
    infoShortcut = null;
    if (!infoDialog) {
      createInfoDialog();
    }
    if (block.dataset.appLauncherUser) {
      infoDialog.dataset.appLauncherUser = 'true';
    }
    infoDialog.querySelector('h2').textContent = label('actions.information');
    infoDialog.querySelector('.app-launcher-info-icon').replaceChildren();
    infoDialog.querySelector('.app-launcher-dialog-body').replaceChildren();
    infoDialog.querySelector('.app-launcher-dialog-status').textContent = '';
    infoDialog.querySelector('.app-launcher-info-toggle').hidden = true;
    infoDialog.style.backgroundColor = getBackgroundColor(block);
    infoDialog.showModal();
    Promise.all([
      requestJSON('GET', undefined, '/shortcuts'),
      requestJSON('GET', undefined, '/categories'),
      block.dataset.appLauncherUser ? loadFavorites() : null
    ]).then(([shortcuts, categories]) => {
      const shortcut = shortcuts.find(other => other.id === id);
      if (!shortcut) {
        throw new Error('Unknown shortcut: ' + id);
      }
      // Another window may have been requested in the meantime.
      if (infoOpener.id === id) {
        infoShortcut = shortcut;
        fillInformation(shortcut, categories);
        updateInfoButton();
      }
    }).catch(() => notify('user.loadError', 'error'));
  }

  /*
   * Blocks.
   */

  function focusBlock(block, id, selector, index) {
    const cards = Array.from(block.querySelectorAll('.app-launcher-card[data-app-launcher-id]'));
    // The same shortcut, or else the one which took its place, or else the tile.
    const card = cards.find(other => other.dataset.appLauncherId === id) || cards[Math.min(index || 0, cards.length - 1)];
    const target = (card && card.querySelector(selector)) || block.querySelector('.app-launcher-manage');
    if (target) {
      target.focus();
    }
  }

  function createTile(block) {
    const link = createElement('a', {
      'class': 'app-launcher-manage',
      href: new XWiki.Document('WebHome', 'AppLauncher').getURL('view', '', 'mine'),
      title: translate('manage')
    });
    link.append(createElement('span', {'class': 'app-launcher-add-symbol', 'aria-hidden': 'true'}, '+'),
      createElement('span', {'class': 'app-launcher-card-name'}, translate('manage')));
    const tile = createElement('li', {'class': 'app-launcher-card app-launcher-add'});
    tile.append(link);
    let list = block.querySelector(':scope > ul.app-launcher-cards');
    if (!list) {
      list = createElement('ul', {'class': 'app-launcher-cards'});
      block.append(list);
    }
    list.append(tile);
  }

  function updateBlock(block, shortcuts) {
    const limit = parseInt(block.dataset.appLauncherLimit, 10);
    const own = block.dataset.appLauncherBlock === 'personal' ? shortcuts.filter(shortcut => !shortcut.byDefault)
      : shortcuts;
    const displayed = limit > 0 ? own.slice(0, limit) : own;
    const icons = block.classList.contains('app-launcher-icons');
    // Remember where the focus is, to put it back after the rebuild.
    const active = block.contains(document.activeElement) ? document.activeElement : null;
    const activeCard = active && active.closest('.app-launcher-card[data-app-launcher-id]');
    const activeIndex = activeCard ? Array.from(activeCard.parentNode.children).indexOf(activeCard) : -1;
    const content = createElement('ul', {'class': 'app-launcher-cards'});
    content.append(...displayed.map(shortcut => createCard(shortcut, icons)));
    let message = null;
    if (!displayed.length) {
      message = createElement('div', {'class': 'box infomessage'}, translate('empty'));
    }
    // Keep the title and the actions, replace the messages and the shortcuts.
    Array.from(block.children).filter(child => !child.matches('.app-launcher-title'))
      .forEach(child => child.remove());
    block.append(...[message, content].filter(Boolean));
    createTile(block);
    addButtons(block);
    if (activeCard) {
      focusBlock(block, activeCard.dataset.appLauncherId,
        active.matches('.app-launcher-star') ? '.app-launcher-star' : 'a, button', activeIndex);
    }
  }

  function updateBlocks(shortcuts) {
    document.querySelectorAll(BLOCK_SELECTOR).forEach(block => updateBlock(block, shortcuts));
  }

  /*
   * Window.
   */

  // The window is displayed in the top layer: give it the background of the page, whatever the color theme.
  function getBackgroundColor(element) {
    for (let current = element; current; current = current.parentElement) {
      const color = getComputedStyle(current).backgroundColor;
      if (color && color !== 'transparent' && !/^rgba\(.*,\s*0\)$/.test(color)) {
        return color;
      }
    }
    return '';
  }

  // XWiki cancels the default action of the Escape key, which would close the window: close it here.
  function closeOnEscape(element) {
    element.addEventListener('keydown', event => {
      if (event.key === 'Escape') {
        event.preventDefault();
        element.close();
      }
    });
  }

  function parseJSON(text) {
    try {
      return JSON.parse(text || '{}');
    } catch (e) {
      // Untranslated labels are displayed as their keys.
      return {};
    }
  }

  function initBlock(block) {
    if (block.dataset.appLauncherReady) {
      return;
    }
    block.dataset.appLauncherReady = 'true';
    if (block.matches(BLOCK_SELECTOR)) {
      const translations = parseJSON(block.dataset.appLauncherL10n);
      l10n = {user: translations.user || l10n.user};
      createTile(block);
    }
    if (block.matches(ACTIONS_SELECTOR)) {
      labels = Object.assign(labels, parseJSON(block.dataset.appLauncherLabels));
      addButtons(block);
      if (block.dataset.appLauncherUser) {
        loadFavorites();
      }
    }
  }

  function initBlocks(root) {
    const element = root && root.jquery ? root[0] : root;
    if (element && element.querySelectorAll) {
      if (element.matches && element.matches(ANY_SELECTOR)) {
        initBlock(element);
      }
      element.querySelectorAll(ANY_SELECTOR).forEach(initBlock);
    }
  }

  $(document).on('xwiki:dom:updated', function(event, data) {
    (data && data.elements ? Array.from(data.elements) : [document]).forEach(initBlocks);
  });
  document.addEventListener('app-launcher:reorder', event => saveOrder(event.detail));
  $(function() {
    initBlocks(document);
  });
});
