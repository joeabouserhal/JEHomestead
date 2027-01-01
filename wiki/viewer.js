// Draws the game's own 3D models with WebGL. Faces are shaded like blocks in the game: each side has a fixed brightness.

const VERTEX = `
attribute vec3 place; attribute vec2 texture; attribute vec3 color;
uniform mat4 camera; uniform vec2 size;
varying vec2 uv; varying vec3 tint;
void main() { gl_Position = camera * vec4(place, 1.0); uv = texture / size; tint = color; }`;
const FRAGMENT = `
precision mediump float;
uniform sampler2D atlas;
varying vec2 uv; varying vec3 tint;
void main() {
	vec4 pixel = texture2D(atlas, uv);
	if (pixel.a < 0.1) discard;
	gl_FragColor = vec4(pixel.rgb * tint * pixel.a, pixel.a);
}`;
const NUMBERS_PER_FACE = 22;
const SAME_PLACE = 0.016; // pixels, a little more than places in models.json are rounded by
const LIFT = 0.005; // pixels
const VIEW = 0.5; // radians from top to bottom
const START = {yaw: Math.PI - 0.6, pitch: 0.5};
const still = matchMedia('(prefers-reduced-motion: reduce)');

const subtract = (a, b) => a.map((value, i) => value - b[i]);
const cross = (a, b) => [a[1] * b[2] - a[2] * b[1], a[2] * b[0] - a[0] * b[2], a[0] * b[1] - a[1] * b[0]];
const dot = (a, b) => a[0] * b[0] + a[1] * b[1] + a[2] * b[2];
const unit = a => a.map(value => value / (Math.hypot(...a) || 1));

/** Whether two faces that lie in one plane cover each other. */
function overlap(a, b) {
	return [a, b].every(face => face.places.every((place, i) => {
		const edge = subtract(face.places[(i + 1) % 4], place);
		const across = unit(cross(face.normal, edge));
		const [inA, inB] = [a, b].map(({places}) => places.map(corner => dot(across, corner)));
		return Math.hypot(...edge) < 0.001 || Math.min(Math.max(...inA), Math.max(...inB)) - Math.max(Math.min(...inA), Math.min(...inB)) > 0.01;
	}));
}

/** Lifts faces off others in the same place, which would flicker. Small ones come on top, as they are details, and otherwise the later ones, as in the game. */
function separate(faces) {
	const order = face => [Math.round(face.height / SAME_PLACE), -Math.round(face.area * 10)];
	// From the lowest up, so each face is lifted before those above it are.
	const sorted = faces.map(face => [face, ...order(face)]).sort((a, b) => a[1] - b[1] || a[2] - b[2]).map(([face]) => face);

	sorted.forEach((below, i) => {
		for (const above of sorted.slice(i + 1)) {
			const missing = below.height + LIFT - above.height;

			if (missing > 0.0001 && missing < 0.1 && dot(below.normal, above.normal) > 0.9999 && overlap(below, above)) {
				above.height += missing;
				above.places = above.places.map(place => place.map((value, n) => value + above.normal[n] * missing));
			}
		}
	});
}

let loading;

function load() {
	loading ??= Promise.all([
		fetch('data/models.json?v=dev').then(answer => answer.json()),
		new Promise((resolve, reject) => {
			const image = new Image();
			image.onload = () => resolve(image);
			image.onerror = reject;
			image.src = 'data/models.png?v=dev';
		}),
	]);
	return loading;
}

/** Corners as x, y, z, u, v, r, g, b: first the solid faces, then those that light shines through. */
function build(models, key) {
	const [shape, skins] = models.items[key];
	const numbers = models.shapes[shape];
	const solid = [];
	const clear = [];
	const low = [Infinity, Infinity, Infinity];
	const high = [-Infinity, -Infinity, -Infinity];
	const faces = [];

	for (let start = 0; start < numbers.length; start += NUMBERS_PER_FACE) {
		const corners = [0, 1, 2, 3].map(i => numbers.slice(start + 2 + i * 5, start + 7 + i * 5));
		const places = corners.map(corner => corner.slice(0, 3).map(value => value / 100));
		const across = cross(subtract(places[2], places[0]), subtract(places[3], places[1]));
		const normal = unit(across);
		faces.push({skin: numbers[start], glows: numbers[start + 1], corners, places, normal, area: Math.hypot(...across) / 2, height: dot(normal, places[0])});
	}

	separate(faces);

	for (const {skin, glows, corners, places, normal} of faces) {
		const [x, y, width, height, translucent] = models.sprites[skins[skin * 2]];
		const color = skins[skin * 2 + 1];
		const side = normal[0] ** 2 * 0.6 + normal[1] ** 2 * (normal[1] > 0 ? 1 : 0.5) + normal[2] ** 2 * 0.8;
		const shade = glows ? 1 : side;
		const points = corners.map((corner, i) => [...places[i], x + corner[3] / 1000 * width, y + corner[4] / 1000 * height,
			(color >> 16 & 255) / 255 * shade, (color >> 8 & 255) / 255 * shade, (color & 255) / 255 * shade]);
		places.forEach(place => place.forEach((value, i) => {
			low[i] = Math.min(low[i], value);
			high[i] = Math.max(high[i], value);
		}));
		(translucent ? clear : solid).push(...[0, 1, 2, 0, 2, 3].flatMap(i => points[i]));
	}

	const data = new Float32Array([...solid, ...clear]);
	const center = low.map((value, i) => (value + high[i]) / 2);
	let radius = 0;

	for (let i = 0; i < data.length; i += 8) {
		radius = Math.max(radius, Math.hypot(data[i] - center[0], data[i + 1] - center[1], data[i + 2] - center[2]));
	}

	return {
		data,
		solid: solid.length / 8,
		clear: clear.length / 8,
		center,
		radius,
	};
}

function camera(model, yaw, pitch, zoom, aspect) {
	const distance = model.radius * 1.06 / Math.sin(VIEW / 2) / zoom;
	const back = [Math.cos(pitch) * Math.sin(yaw), Math.sin(pitch), Math.cos(pitch) * Math.cos(yaw)];
	const right = unit(cross([0, 1, 0], back));
	const up = cross(back, right);
	const eye = model.center.map((value, i) => value + back[i] * distance);
	const near = Math.max(0.5, distance - model.radius * 1.1);
	const far = distance + model.radius * 1.1;
	const f = 1 / Math.tan(VIEW / 2);
	const depth = (far + near) / (near - far);
	const rows = [
		[...right.map(value => value * f / aspect), -dot(right, eye) * f / aspect],
		[...up.map(value => value * f), -dot(up, eye) * f],
		[...back.map(value => value * depth), -dot(back, eye) * depth + 2 * far * near / (near - far)],
		[...back.map(value => -value), dot(back, eye)],
	];
	return new Float32Array([0, 1, 2, 3].flatMap(column => rows.map(row => row[column])));
}

/** Shows models on a canvas. Throws if the browser can't draw in 3D. */
export class Viewer {
	constructor(canvas) {
		this.canvas = canvas;
		const gl = this.gl = canvas.getContext('webgl', {antialias: true, alpha: true});

		if (!gl) {
			throw new Error('No WebGL');
		}

		const program = gl.createProgram();

		for (const [kind, source] of [[gl.VERTEX_SHADER, VERTEX], [gl.FRAGMENT_SHADER, FRAGMENT]]) {
			const shader = gl.createShader(kind);
			gl.shaderSource(shader, source);
			gl.compileShader(shader);
			gl.attachShader(program, shader);
		}

		gl.linkProgram(program);
		gl.useProgram(program);
		gl.bindBuffer(gl.ARRAY_BUFFER, gl.createBuffer());
		[['place', 3, 0], ['texture', 2, 12], ['color', 3, 20]].forEach(([name, size, offset]) => {
			const place = gl.getAttribLocation(program, name);
			gl.enableVertexAttribArray(place);
			gl.vertexAttribPointer(place, size, gl.FLOAT, false, 32, offset);
		});
		this.cameraPlace = gl.getUniformLocation(program, 'camera');
		this.sizePlace = gl.getUniformLocation(program, 'size');
		gl.enable(gl.DEPTH_TEST);
		gl.enable(gl.CULL_FACE);
		gl.blendFunc(gl.ONE, gl.ONE_MINUS_SRC_ALPHA);
		this.listen();
	}

	/** @returns whether there is a model */
	async show(key) {
		this.wanted = key;
		const [models, image] = await load();

		if (this.wanted !== key || !models.items[key]) {
			return Boolean(models.items[key]);
		}

		const gl = this.gl;

		if (!this.ready) {
			gl.bindTexture(gl.TEXTURE_2D, gl.createTexture());
			gl.texImage2D(gl.TEXTURE_2D, 0, gl.RGBA, gl.RGBA, gl.UNSIGNED_BYTE, image);
			[gl.TEXTURE_MIN_FILTER, gl.TEXTURE_MAG_FILTER].forEach(filter => gl.texParameteri(gl.TEXTURE_2D, filter, gl.NEAREST));
			[gl.TEXTURE_WRAP_S, gl.TEXTURE_WRAP_T].forEach(wrap => gl.texParameteri(gl.TEXTURE_2D, wrap, gl.CLAMP_TO_EDGE));
			gl.uniform2f(this.sizePlace, image.width, image.height);
			this.ready = true;
		}

		this.model = build(models, key);
		// Unlike all other blocks, chests are modelled with their front to the south.
		this.half = key.endsWith('chest') ? Math.PI : 0;
		gl.bufferData(gl.ARRAY_BUFFER, this.model.data, gl.STATIC_DRAW);
		this.start();
		return true;
	}

	/** Looks from the front again. Not when only the wood or the color changes. */
	reset() {
		Object.assign(this, START, {zoom: 1, turning: !still.matches});
	}

	start() {
		this.last = undefined;
		cancelAnimationFrame(this.frame);
		this.frame = requestAnimationFrame(time => this.draw(time));
	}

	stop() {
		cancelAnimationFrame(this.frame);
		this.wanted = undefined;
	}

	draw(time) {
		const {gl, canvas, model} = this;

		if (this.turning && this.last) {
			this.yaw += Math.min(100, time - this.last) * 0.0004;
		}

		this.last = time;
		const scale = Math.min(3, devicePixelRatio);
		const width = Math.round(canvas.clientWidth * scale);
		const height = Math.round(canvas.clientHeight * scale);

		if (canvas.width !== width || canvas.height !== height) {
			canvas.width = width;
			canvas.height = height;
		}

		gl.viewport(0, 0, width, height);
		gl.clear(gl.COLOR_BUFFER_BIT | gl.DEPTH_BUFFER_BIT);
		gl.uniformMatrix4fv(this.cameraPlace, false, camera(model, this.yaw + this.half, this.pitch, this.zoom, width / height));
		gl.disable(gl.BLEND);
		gl.drawArrays(gl.TRIANGLES, 0, model.solid);
		gl.enable(gl.BLEND);
		gl.depthMask(false);
		gl.drawArrays(gl.TRIANGLES, model.solid, model.clear);
		gl.depthMask(true);

		if (this.turning) {
			this.frame = requestAnimationFrame(next => this.draw(next));
		}
	}

	turn(yaw, pitch, zoom = 1) {
		this.turning = false;
		this.yaw += yaw;
		this.pitch = Math.max(-1.5, Math.min(1.5, this.pitch + pitch));
		this.zoom = Math.max(0.6, Math.min(4, this.zoom * zoom));

		if (this.model) {
			this.start();
		}
	}

	listen() {
		const {canvas} = this;
		const fingers = new Map();
		const gap = () => {
			const [a, b] = [...fingers.values()];
			return Math.hypot(a.x - b.x, a.y - b.y);
		};
		canvas.addEventListener('pointerdown', event => {
			canvas.setPointerCapture(event.pointerId);
			fingers.set(event.pointerId, {x: event.clientX, y: event.clientY});
		});
		canvas.addEventListener('pointermove', event => {
			const before = fingers.get(event.pointerId);

			if (!before) {
				return;
			}

			const gapBefore = fingers.size === 2 ? gap() : 0;
			fingers.set(event.pointerId, {x: event.clientX, y: event.clientY});

			if (fingers.size === 2) {
				this.turn(0, 0, gap() / gapBefore);
			} else {
				this.turn((before.x - event.clientX) * 0.01, (event.clientY - before.y) * 0.01);
			}
		});
		['pointerup', 'pointercancel'].forEach(name => canvas.addEventListener(name, event => fingers.delete(event.pointerId)));
		// Fingers turn and zoom the model, and don't scroll the page. Older browsers don't know "touch-action" in style.css.
		canvas.addEventListener('touchmove', event => event.preventDefault(), {passive: false});
		canvas.addEventListener('wheel', event => {
			event.preventDefault();
			this.turn(0, 0, Math.exp(-event.deltaY * 0.0015));
		}, {passive: false});
		canvas.addEventListener('keydown', event => {
			const turns = {ArrowLeft: [0.15, 0], ArrowRight: [-0.15, 0], ArrowUp: [0, 0.1], ArrowDown: [0, -0.1], '+': [0, 0, 1.15], '-': [0, 0, 0.87]};

			if (turns[event.key]) {
				event.preventDefault();
				this.turn(...turns[event.key]);
			}
		});
	}
}
