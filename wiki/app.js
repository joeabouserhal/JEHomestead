import {Viewer} from './viewer.js?v=dev';

const SHEET = {columns: 32, step: 72, gap: 4, size: 64};
const CRAFTING_TABLE = 'minecraft:crafting_table';
/** Where each kind of recipe is made. The first one names it. */
const STATIONS = {
	crafting: [CRAFTING_TABLE],
	cooking: ['cooking_station'],
	baking: ['bakers_oven'],
	cutting: ['cutting_board'],
	blending: ['blender'],
	furniture: ['furniture_workbench'],
	windows: ['glass_cutter'],
};
const FIRES = {smelting: ['minecraft:furnace'], smoking: ['minecraft:smoker', 'stove'], campfire_cooking: ['minecraft:campfire']};
const TITLES = {crafting: 'Craft', cooking: 'Make at the cooking station', baking: 'Bake', cutting: 'Cut with a knife', blending: 'Blend',
	furniture: 'Make at the furniture workbench', windows: 'Cut at the glass cutter', fire: 'Cook'};
const MILLIS_PER_ITEM = 1200;
const still = matchMedia('(prefers-reduced-motion: reduce)');
const $ = id => document.getElementById(id);

const [wiki, changelog] = await Promise.all(['data/items.json?v=dev', 'changelog.json?v=dev'].map(file => fetch(file).then(answer => answer.json())));
const {items, entries, tabs, recipes, plants, about, howTo} = wiki;
/** Which entry an item belongs to: itself, or the piece of furniture that it is one kind of. */
const entryOf = {};
const places = {};
const recipesFor = {};
const uses = {};

for (const [sheet, keys] of Object.entries(wiki.icons)) {
	keys.forEach((key, index) => places[key] = {sheet, index, rows: Math.ceil(keys.length / SHEET.columns)});
}

for (const [id, entry] of Object.entries(entries)) {
	entry.items.forEach(item => entryOf[item] = id);
}

for (const recipe of recipes) {
	(recipesFor[recipe.out] ??= []).push(recipe);

	// Minecraft's own items are only there as ingredients.
	if (recipe.out.startsWith('minecraft:')) {
		continue;
	}

	for (const slot of recipe.in) {
		for (const item of [slot, ...slot.or ?? []].flatMap(part => part.items)) {
			(uses[item] ??= new Map()).set(entryOf[recipe.out] ?? recipe.out, uses[item].get(entryOf[recipe.out] ?? recipe.out) ?? recipe.out);
		}
	}
}

const name = item => items[item].name;
const title = entry => entries[entry]?.title ?? name(entry);
const firstItem = entry => entries[entry]?.items[0] ?? entry;
const link = item => '#' + item;

// --- Small parts ---

function el(tag, options = {}, ...children) {
	const node = document.createElement(tag);

	for (const [key, value] of Object.entries(options)) {
		if (key === 'class') {
			node.className = value;
		} else if (key.startsWith('on')) {
			node.addEventListener(key.slice(2), value);
		} else if (value !== false && value !== undefined) {
			node.setAttribute(key, value === true ? '' : value);
		}
	}

	node.append(...children.filter(child => child !== null && child !== undefined));
	return node;
}

function setIcon(node, item, size) {
	const {sheet, index, rows} = places[item];
	const scale = size / SHEET.size;
	const x = (index % SHEET.columns * SHEET.step + SHEET.gap) * scale;
	const y = (Math.floor(index / SHEET.columns) * SHEET.step + SHEET.gap) * scale;
	node.style.cssText = `width:${size}px;height:${size}px;background:url(data/${sheet}.png?v=dev) -${x}px -${y}px / ${SHEET.columns * SHEET.step * scale}px ${rows * SHEET.step * scale}px`;
}

function icon(item, size) {
	const node = el('span', {class: 'icon', 'aria-hidden': 'true'});
	setIcon(node, item, size);
	return node;
}

/** A link with an item's picture in a slot. With several items, it shows them in turn. */
function slot(choices, count = 1, size = 48) {
	if (!choices.length) {
		return el('span', {class: 'slot empty', style: `width:${size + 8}px;height:${size + 8}px`});
	}

	const picture = icon(choices[0], size);
	const node = el('a', {class: 'slot', href: link(choices[0]), 'data-tip': name(choices[0]), 'aria-label': (count > 1 ? count + ' ' : '') + name(choices[0])}, picture,
		count > 1 ? el('span', {class: 'count', 'aria-hidden': 'true'}, String(count)) : null);

	if (choices.length > 1) {
		node.choices = choices;
		node.show = index => {
			const item = choices[index % choices.length];
			setIcon(picture, item, size);
			node.href = link(item);
			node.dataset.tip = name(item);
			node.setAttribute('aria-label', name(item));
		};
	}

	return node;
}

const seconds = ticks => ticks / 20 + ' s';

/** "Any Planks" for many of one kind, or else their names. */
function label(part) {
	const count = part.count > 1 ? part.count + ' ' : '';

	if (part.items.length === 1) {
		return [count, el('a', {href: link(part.items[0])}, name(part.items[0]))];
	}

	const ends = new Set(part.items.map(item => name(item).split(' ').at(-1)));

	if (ends.size === 1 && part.items.length > 2) {
		return [count, 'any ', el('a', {href: link(part.items[0])}, [...ends][0])];
	}

	if (part.items.length > 4) {
		return [count, 'any of ' + part.items.length + ' kinds of fruit'];
	}

	return [count, ...part.items.flatMap((item, i) => [i ? ' or ' : '', el('a', {href: link(item)}, name(item))])];
}

// --- The list ---

const tiles = (list, size = 64) => el('div', {class: 'tiles'}, ...list.map(item => {
	const shown = entries[entryOf[item]]?.items[0] === item ? title(entryOf[item]) : name(item);
	return el('a', {class: 'tile', href: link(item), 'data-tip': shown, 'aria-label': shown},
		el('span', {class: 'slot'}, icon(item, size)), el('span', {class: 'tile-name', 'aria-hidden': 'true'}, shown));
}));

const section = (heading, ...content) => el('section', {class: 'shelf'}, el('h2', {}, heading), ...content);

const howToTitle = Object.fromEntries(howTo.map(([text, entry]) => [entry, text]));

function howToPages() {
	return howTo.map(([text, entry]) => el('article', {class: 'recipe-card', id: 'how-to-' + entry},
		el('h2', {}, entry === 'install' ? el('img', {src: 'img/icon.png', alt: '', width: 48, height: 48}) : slot([{buffs: 'orange_juice', photos_on_servers: 'gold_picture_frame'}[entry] ?? firstItem(entry)]), text),
		el(entry === 'install' ? 'ol' : 'ul', {}, ...about[entry].map(line => el('li', {}, line))),
		entry === 'install' ? el('a', {class: 'plate-button', href: 'https://github.com/joeabouserhal/JEHomestead/releases/latest'}, 'Download the mod') : null));
}

const dateFormat = new Intl.DateTimeFormat('en', {dateStyle: 'long', timeZone: 'UTC'});

function changelogPages() {
	return changelog.map(({version, date, changes, items: changed}) => el('article', {class: 'recipe-card'},
		el('h2', {}, 'Version ' + version, el('time', {datetime: date}, dateFormat.format(new Date(date)))),
		el('ul', {}, ...changes.map(line => el('li', {}, line))),
		changed ? el('div', {class: 'row'}, ...changed.map(item => slot([item]))) : null,
		el('p', {class: 'small'}, el('a', {href: 'https://github.com/joeabouserhal/JEHomestead/releases/tag/v' + version}, `Get ${version} on GitHub`))));
}

/** What is new, until it is closed. It comes back with the next version. */
const NEWS_KEY = 'jehomestead-news-closed';

function newsClosed() {
	try {
		return localStorage.getItem(NEWS_KEY) === changelog[0].version;
	} catch {
		return false; // Storage is turned off in this browser.
	}
}

function closeNews() {
	try {
		localStorage.setItem(NEWS_KEY, changelog[0].version);
	} catch {
		// It stays closed until the wiki is opened again.
	}

	$('news').remove();
	$('board').focus({preventScroll: true});
}

function showNews() {
	const {version, summary, changes, items: changed} = changelog[0];

	if (newsClosed()) {
		$('news').remove();
		return;
	}

	$('news').replaceChildren(
		el('div', {class: 'news-text'},
			el('h2', {id: 'news-title'}, 'New in version ' + version),
			el('p', {}, summary ?? changes[0], ' ', el('a', {href: '#/changelog'}, 'See all changes'))),
		el('div', {class: 'row'}, ...(changed ?? []).slice(0, 6).map(item => slot([item]))),
		el('button', {type: 'button', class: 'page-button', 'aria-label': 'Close the news', onclick: closeNews}, 'Close'));
	$('news').hidden = false;
}

/** The tabs with text instead of items. */
const textPages = {'how-to': howToPages, changelog: changelogPages};

function tabContent(tab) {
	return tab.sections.map(part => section(part.title, tiles(part.entries.map(firstItem))));
}

const allTabs = [{id: '', title: 'All'}, ...tabs, {id: 'how-to', title: 'How to'}, {id: 'changelog', title: 'Changelog'}];
let openTab = '';

function showTab(id) {
	hideTip();
	openTab = allTabs.some(tab => tab.id === id) ? id : '';
	$('tabs').replaceChildren(...allTabs.map(tab => el('a', {class: 'tab', href: '#/' + tab.id, 'aria-current': tab.id === openTab ? 'page' : undefined}, tab.title)));
	$('tabs').querySelector('[aria-current]').scrollIntoView({block: 'nearest', inline: 'center'});
	const tab = tabs.find(entry => entry.id === openTab);
	$('board').className = textPages[openTab] ? 'board ' + openTab : 'board';
	$('board').replaceChildren(...textPages[openTab] ? textPages[openTab]() : tab ? tabContent(tab) : tabs.flatMap(tabContent));
}

/** Everything in the order of the tabs, with its name and its ingredients' names to search in. */
const searchable = tabs.flatMap(tab => tab.sections).flatMap(part => part.entries).map(entry => {
	const kinds = entries[entry]?.items ?? [entry];
	const ingredients = kinds.flatMap(kind => recipesFor[kind] ?? []).flatMap(recipe => recipe.in)
		.flatMap(part => [part, ...part.or ?? []]).filter(part => part.items.length < 5).flatMap(part => part.items);
	return {kinds, called: [title(entry), ...kinds.map(name)].map(simple), with: [...new Set(ingredients)].map(name).map(simple)};
});

/** Without accents and capitals, so that "eclair" finds Éclair. */
function simple(text) {
	return text.normalize('NFD').replace(/[\u0300-\u036f']/g, '').toLowerCase();
}

function search(text) {
	hideTip();
	const words = simple(text).trim().split(/\s+/);
	const fits = where => words.every(word => where.split(/[\s,]+/).some(part => part.startsWith(word))) || where.includes(words.join(' '));
	const called = [];
	const made = [];

	for (const entry of searchable) {
		const index = entry.called.findIndex(fits);

		if (index >= 0) {
			called.push(entry.kinds[Math.max(0, index - 1)]);
		} else if (entry.with.some(fits)) {
			made.push(entry.kinds[0]);
		}
	}

	$('tabs').querySelectorAll('[aria-current]').forEach(tab => tab.removeAttribute('aria-current'));
	$('board').className = 'board';
	$('board').replaceChildren(
		...called.length ? [section(`Called “${text.trim()}”`, tiles(called))] : [],
		...made.length ? [section(`Made with “${text.trim()}”`, tiles(made))] : [],
		...called.length + made.length ? [] : [el('p', {class: 'note'}, `Nothing is called or made with “${text.trim()}”. Try an ingredient, like cheese or planks.`)]);
}

// --- The page of one item ---

function hunger(points) {
	return el('span', {class: 'hunger', role: 'img', 'aria-label': points + ' hunger points'},
		...Array.from({length: Math.ceil(points / 2)}, (_, i) => el('img', {src: points - i * 2 === 1 ? 'img/hunger_half.png' : 'img/hunger.png', alt: '', width: 18, height: 18})));
}

function duration(seconds) {
	return seconds < 60 ? `${seconds} seconds` : seconds === 60 ? '1 minute' : `${seconds / 60} minutes`;
}

function facts(item) {
	const fact = items[item];
	const rows = [];
	const row = (term, ...value) => rows.push(el('div', {}, el('dt', {}, term), el('dd', {}, ...value)));

	if (fact.hunger) {
		row('Restores', hunger(fact.hunger));
	}

	for (const effect of fact.effects ?? []) {
		row('Gives', `${effect.name} for ${duration(effect.seconds)}${effect.chance < 1 ? `, ${Math.round(effect.chance * 100)} % of the time` : ''}`);
	}

	if (fact.remainder) {
		row('Leaves', el('a', {href: link(fact.remainder)}, name(fact.remainder)));
	}

	if (fact.slices) {
		row('Serves', `${fact.slices} slices`);
	}

	if (fact.whole) {
		row('Cut from', el('a', {href: link(fact.whole)}, name(fact.whole)));
	}

	if (fact.slots) {
		row('Holds', `${fact.slots} stacks, or ${fact.slots * 2} as a double chest`);
	}

	if (item.startsWith('minecraft:')) {
		row('From', 'Minecraft itself');
	}

	return rows.length ? el('dl', {class: 'facts'}, ...rows) : null;
}

function stations(recipe) {
	const made = recipe.type === 'fire' ? Object.entries(recipe.times).flatMap(([kind, time]) => FIRES[kind].map(block => [block, time]))
		: STATIONS[recipe.type].map(block => [block, recipe.time]);
	return el('ul', {class: 'stations'}, ...made.map(([block, time]) =>
		el('li', {}, el('a', {href: link(block)}, icon(block, 32), name(block)), time ? el('span', {class: 'time'}, seconds(time)) : null)));
}

function recipeCard(recipe) {
	const crafting = recipe.type === 'crafting';
	let inputs;

	if (crafting) {
		const width = recipe.width || 3;
		const cells = Array.from({length: 9}, (_, i) => i % 3 < width ? recipe.in[Math.floor(i / 3) * width + i % 3] : undefined);
		inputs = el('div', {class: 'grid'}, ...cells.map(cell => slot(cell?.items ?? [])));
	} else {
		inputs = el('div', {class: 'row'}, ...recipe.in.map(part => slot(part.items, part.count)));
	}

	// The same ingredient in several places of the grid is listed once.
	const list = new Map();

	for (const part of recipe.in.filter(cell => cell.items.length)) {
		const key = part.items.join();
		list.set(key, {...part, count: (list.get(key)?.count ?? 0) + part.count});
	}

	return el('article', {class: 'recipe'},
		el('h3', {}, TITLES[recipe.type]),
		stations(recipe),
		el('div', {class: 'steps'}, inputs,
			el('div', {class: 'result'}, el('span', {class: 'arrow', role: 'img', 'aria-label': 'makes'}), slot([recipe.out], recipe.count))),
		recipe.fallback ? el('p', {class: 'small'}, recipe.out === 'swirl_milkshake' ? 'For any other mix of ice cream, or of ice cream and fruit.' : 'For any three fruits that make no other drink.')
			: el('ul', {class: 'needs'}, ...[...list.values()].map(part => el('li', {}, ...label(part),
				...(part.or ?? []).flatMap(other => [' or ', ...label(other)])))),
		crafting && !recipe.width && list.size > 1 ? el('p', {class: 'small'}, 'In any order.') : null);
}

function growing(item) {
	const plant = plants.find(entry => [entry.food, entry.from, entry.leaves].includes(item));

	if (!plant) {
		return null;
	}

	const parts = [plant.from, plant.leaves, plant.food].filter(part => part && part !== item);
	return el('article', {class: 'recipe'},
		el('h3', {}, 'Grow'),
		el('p', {}, plant.about),
		parts.length ? el('ul', {class: 'stations'}, ...parts.map(part => el('li', {}, el('a', {href: link(part)}, icon(part, 32), name(part))))) : null,
		...plant.places.filter(place => place.biomes.length).map(place => el('div', {class: 'place'}, el('h4', {}, place.chance), el('p', {}, place.biomes.join(', ')))));
}

/** Lets visitors choose the wood, the top or the color of a piece. */
function picker(item) {
	const entry = entries[entryOf[item]];

	if (!entry?.axes.length) {
		return null;
	}

	const {axes} = entry;
	const index = entry.items.indexOf(item);
	const last = axes.length > 1 ? axes[1].options.length : 1;
	const chosen = axes.length > 1 ? [Math.floor(index / last), index % last] : [index];
	return el('div', {class: 'picker'}, ...axes.map((axis, number) => el('div', {role: 'group', 'aria-label': axis.name},
		el('h3', {}, axis.name, el('span', {}, axis.options[chosen[number]][0])),
		el('div', {class: 'options'}, ...axis.options.map(([text, picture], option) => {
			const target = entry.items[number ? chosen[0] * last + option : option * last + (chosen[1] ?? 0)];
			return el('button', {type: 'button', class: 'slot', 'data-tip': text, 'aria-label': text, 'aria-pressed': String(option === chosen[number]),
				onclick: () => choose(target, axis.name, option)}, icon(picture, 32));
		})))));
}

function choose(item, axis, option) {
	trail[trail.length - 1] = item;
	history.replaceState({trail, fromList}, '', link(item));
	showPage(item, true);
	$('page').querySelector(`[aria-label="${axis}"]`).querySelectorAll('button')[option].focus({preventScroll: true});
}

const canvas = el('canvas', {class: 'model', tabindex: '0', role: 'img'});
const modelHint = el('p', {class: 'small'}, 'Drag to turn, scroll or pinch to zoom');
let viewer;

function showModel(item, sameEntry) {
	canvas.setAttribute('aria-label', `3D model of ${name(item)}. Turn it with the arrow keys, zoom with plus and minus.`);
	const instead = () => {
		const picture = el('div', {class: 'model flat'}, icon(item, 128));
		canvas.replaceWith(picture);
		modelHint.hidden = true;
	};

	try {
		viewer ??= new Viewer(canvas);
	} catch {
		instead();
		return;
	}

	if (!sameEntry) {
		viewer.reset();
	}

	viewer.show(item).then(found => found || instead(), instead);
}

function showPage(item, sameEntry = false) {
	const entry = entryOf[item] ?? item;
	const text = about[entry];
	const used = [...uses[item]?.values() ?? []].filter(result => result !== item);
	const body = $('page-body');
	const scroll = body.scrollTop;
	body.replaceChildren(
		el('div', {class: 'left'},
			el('div', {class: 'title'}, icon(item, 64), el('h2', {id: 'page-title', tabindex: '-1'}, name(item))),
			facts(item),
			el('figure', {}, canvas, modelHint),
			picker(item)),
		el('div', {class: 'right'},
			text ? el('div', {class: 'about'}, ...text.map(line => el('p', {}, line))) : null,
			growing(item),
			...(recipesFor[item] ?? []).map(recipeCard),
			items[item].whole ? el('p', {}, 'Or place the whole one, and use a knife on it to cut off a slice.') : null,
			used.length ? el('article', {class: 'recipe'}, el('h3', {}, 'Used in'),
				el('div', {class: 'row'}, ...used.map(result => slot([result])))) : null,
			!text && !used.length && !recipesFor[item] && !plants.some(plant => plant.from === item || plant.food === item || plant.leaves === item)
				? el('p', {}, 'An item from Minecraft itself.') : null));
	body.scrollTop = sameEntry ? scroll : 0;
	$('back').hidden = trail.length < 2;
	$('trail').replaceChildren(...trail.map((step, i) => el('li', {}, i === trail.length - 1 ? el('span', {'aria-current': 'page'}, name(step))
		: el('a', {href: link(step)}, name(step)))));
	$('trail').scrollLeft = $('trail').scrollWidth;
	document.title = name(item) + ', JEHomestead Wiki';
	hideTip();

	if (!$('page').open) {
		$('page').showModal();
	}

	if (!sameEntry) {
		$('page-title').focus({preventScroll: true});
	}

	showModel(item, sameEntry);
}

/** The items that were opened one after the other. The browser's history holds the same ones, and each of its pages remembers its trail. */
let trail = [];
/** Whether the list comes before the trail in the history. It doesn't if a shared link opened the item. */
let fromList = false;
let started = false;

function closePage() {
	trail = [];
	viewer?.stop();
	document.title = 'JEHomestead Wiki';

	if ($('page').open) {
		$('page').close();
	}
}

function leavePage() {
	if (fromList) {
		history.go(-trail.length);
	} else {
		location.hash = '#/' + openTab;
	}
}

/** Shows what the address says: "#/meals" is a tab, and "#falafel_wrap" an item. */
function navigate() {
	const address = decodeURIComponent(location.hash.slice(1));

	if (items[address]) {
		if (!$('board').querySelector('.shelf, .recipe-card')) {
			showTab('');
		}

		if (history.state?.trail) {
			({trail, fromList} = history.state);
		} else {
			fromList = trail.length ? fromList : started;
			trail = [...trail, address];
			history.replaceState({trail, fromList}, '');
		}

		started = true;
		showPage(address);
		return;
	}

	const tab = address.replace('/', '');
	const wasOpen = $('page').open;
	started = true;
	closePage();

	if (!wasOpen || tab !== openTab) {
		$('search').value = '';
		showTab(tab);
	}
}

addEventListener('hashchange', navigate);
$('close').addEventListener('click', leavePage);
$('back').addEventListener('click', () => history.back());
// Phones close an open dialog with their back gesture. "closedby" in index.html turns that off, so that it goes back to the item before.
// Browsers that don't know "closedby" end up here.
$('page').addEventListener('cancel', event => {
	event.preventDefault();
	history.back();
});
$('page').addEventListener('click', event => {
	if (event.target === $('page')) {
		leavePage();
		return;
	}

	// An item that is already in the trail is gone back to, and not opened again.
	const address = decodeURIComponent(event.target.closest('a')?.hash.slice(1) ?? '');
	const step = trail.lastIndexOf(address, -2);

	if (trail.length > 1 && step >= 0 && !event.ctrlKey && !event.metaKey && !event.shiftKey) {
		event.preventDefault();
		history.go(step - trail.length + 1);
	}
});
$('search').addEventListener('input', event => event.target.value.trim() ? search(event.target.value) : showTab(openTab));
$('tabs').addEventListener('click', event => {
	// The address doesn't change when the tab of a search is clicked again.
	if (event.target.hash === location.hash) {
		$('search').value = '';
		showTab(openTab);
	}
});
addEventListener('keydown', event => {
	if (event.key === 'Escape' && $('page').open) {
		event.preventDefault();
		leavePage();
	} else if (event.key === '/' && !$('page').open && document.activeElement !== $('search')) {
		event.preventDefault();
		$('search').focus();
	}
});

// --- Names next to the mouse, as in the game ---

const tip = $('tip');

function hideTip() {
	tip.hidden = true;
}

function showTip(target, x, y) {
	const parent = $('page').open ? $('page') : document.body;

	if (tip.parentNode !== parent) {
		parent.append(tip);
	}

	tip.textContent = target.dataset.tip;
	tip.hidden = false;
	const {width, height} = tip.getBoundingClientRect();
	tip.style.left = Math.max(4, Math.min(innerWidth - width - 4, x + 14)) + 'px';
	tip.style.top = Math.max(4, y - height - 10) + 'px';
}

document.addEventListener('pointermove', event => {
	const target = event.pointerType === 'mouse' && event.target.closest?.('[data-tip]');
	target ? showTip(target, event.clientX, event.clientY) : hideTip();
});
document.addEventListener('focusin', event => {
	const target = event.target.closest('[data-tip]');

	if (target?.matches(':focus-visible')) {
		const {left, top} = target.getBoundingClientRect();
		showTip(target, left, top);
	} else {
		hideTip();
	}
});
document.addEventListener('scroll', hideTip, true);

let turn = 0;
setInterval(() => {
	if (!still.matches && !document.hidden) {
		turn++;
		$('page-body').querySelectorAll('.slot').forEach(node => node.choices && !node.matches(':hover, :focus') && node.show(turn));
	}
}, MILLIS_PER_ITEM);

showNews();
navigate();
