import assert from "node:assert/strict";
import { readFileSync, existsSync } from "node:fs";
import { apk, mirror, version, sha256, bytes, released } from "./download.mjs";

const host = "https://momoding.pages.dev";
const load = (file) => readFileSync("dist/" + file, "utf8");
const sitemap = load("sitemap.xml");
const locations = [...sitemap.matchAll(/<loc>([^<]+)<\/loc>/g)].map(
  (match) => match[1],
);
const dated = [...sitemap.matchAll(
  /<url><loc>([^<]+)<\/loc><lastmod>(\d{4}-\d{2}-\d{2})<\/lastmod>(?:<video:video>.*?<\/video:video>)?<\/url>/g,
)];
assert.deepEqual(dated.map((entry) => entry[1]), locations, "Missing sitemap date");
for (const [, loc, date] of dated) {
  const time = Date.parse(date);
  assert.ok(Number.isFinite(time) && time <= Date.now(), "Invalid or future date: " + loc);
  assert.equal(new Date(time).toISOString().slice(0, 10), date, loc);
}
const pages = new Set(locations);
assert.equal(pages.size, locations.length);
assert.ok(pages.has(host + "/download/") && pages.has(host + "/en/download/"));
assert.ok(load("robots.txt").includes(host + "/sitemap.xml"));
const titles = new Set(),
  descriptions = new Set();
for (const url of pages) {
  const { pathname, origin } = new URL(url);
  assert.equal(origin, host);
  const html = load(pathname.slice(1) + "index.html");
  const cn = pathname.replace(/^\/en\//, "/");
  assert.ok(html.includes('rel="canonical" href="' + url + '"'));
  for (const [locale, path] of [
    ["zh-Hans", cn],
    ["en", "/en" + cn],
    ["x-default", cn],
  ]) {
    assert.ok(
      pages.has(host + path) &&
        html.includes('hreflang="' + locale + '" href="' + host + path + '"'),
    );
  }
  titles.add(html.match(/<title>(.+?)<\/title>/)[1]);
  descriptions.add(html.match(/name="description" content="([^"]+)"/)[1]);
  assert.equal((html.match(/<h1>/g) || []).length, 1);
  assert.ok(!html.includes("noindex"));
  const schema = JSON.parse(
    html.match(/<script type="application\/ld\+json">(.+?)<\/script>/)[1],
  );
  assert.equal(schema["@graph"][0].url, url);
  for (const [, target] of html.matchAll(/(?:href|src|poster)="([^"]+)"/g)) {
    const local = new URL(target, url);
    if (local.origin === host && !pages.has(host + local.pathname))
      assert.ok(existsSync("dist" + local.pathname), target);
  }
  for (const href of [apk, mirror])
    assert.ok(html.includes('href="' + href + '"'));
  if (cn === "/download/")
    assert.ok(html.includes(sha256) && html.includes(released));
}
assert.equal(titles.size, pages.size);
assert.equal(descriptions.size, pages.size);
console.log(pages.size, "pages verified");
if (process.argv.includes("--release")) {
  const res = await fetch(
    "https://api.github.com/repos/1zhangyy1/momoding/releases/latest",
    { headers: { "User-Agent": "Momoding-website-release-check" } },
  );
  assert.ok(res.ok, "Release check unavailable: HTTP " + res.status);
  const latest = await res.json();
  assert.equal(
    latest.tag_name,
    "v" + version,
    "Review the new Android release before updating download.mjs",
  );
  const asset = latest.assets.find((a) => a.browser_download_url === apk);
  assert.ok(asset, "APK link differs from the published asset");
  assert.equal(asset.digest, "sha256:" + sha256);
  assert.equal(asset.size, bytes);
  assert.equal(latest.published_at.slice(0, 10), released);
  console.log("GitHub release metadata verified:", version);
}

// The README links directly to these examples. Check the target, not only the page.
for (const language of ["", "en/"]) {
  const home = load(language + "index.html");
  const water = load(language + "android-mini-app/index.html");
  const download = load(language + "download/index.html");
  const readme = readFileSync(
    language ? "../README.en.md" : "../README.md",
    "utf8",
  );
  for (const [page, html] of [
    ["", home],
    ["android-mini-app/", water],
  ]) {
    assert.equal((html.match(/id="demo"/g) || []).length, 1);
    assert(readme.includes(host + "/" + language + page + "#demo"));
  }
  const watch = host + "/" + language + "android-widget-demo/";
  assert(pages.has(watch) && readme.includes(watch));
  const film = load(language + "android-widget-demo/index.html");
  const video = JSON.parse(film.match(/application\/ld\+json">(.+?)<\/script>/)[1])["@graph"][0];
  assert.equal(video["@type"], "VideoObject");
  assert.equal(video.contentUrl, host + "/kyoto.mp4");
  assert.equal(video.thumbnailUrl, host + "/kyoto-widget.webp");
  assert.equal(video.duration, "PT12S");
  assert(film.includes('<video ') && film.includes('controls playsinline'));
  for (const id of ["start", "app", "widget", "result"]) {
    assert(film.includes('data-step="' + id + '"'));
    assert(film.indexOf('id="' + id + '"') > film.indexOf('<div class="player">'));
    assert(film.indexOf('id="' + id + '"') < film.indexOf("<video "));
  }
  const entry = sitemap.split("<loc>" + watch + "</loc>")[1].split("</url>")[0];
  for (const value of [video.contentUrl, video.thumbnailUrl, video.uploadDate])
    assert(entry.includes(">" + value + "<"));
  assert(home.includes('href="' + new URL(watch).pathname + '"'));
  const keys = [...home.matchAll(/data-item="(\d+)"/g)].map((m) => m[1]);
  assert.deepEqual(keys, ["0", "1", "2", "0", "1", "2"]);
  assert.deepEqual(
    [...water.matchAll(/name="volume" value="(\d+)"/g)].map((m) => m[1]),
    ["250", "350", "500"],
  );
  assert(water.includes('href="#edit-prompt"'));
  assert.match(water, /<blockquote id="edit-prompt">\s*<p>[^<]*250[^<]*350[^<]*500/);
  assert(water.includes("data-add") && water.includes("data-undo"));
  assert(download.includes(language ? "/android-en.svg" : "/android-zh.svg"));
  for (const page of locations.filter(
    (loc) => loc.startsWith(host + "/en/") === !!language,
  )) {
    const html = load(page.slice(host.length + 1) + "index.html");
    const tracker = page.endsWith("/android-mini-app/");
    const image = (tracker ? "/share-water-" : "/share-") + (language ? "en.jpg" : "zh.jpg");
    assert(html.includes('name="twitter:image" content="' + host + image + '"'));
    if (tracker) {
      const graph = JSON.parse(html.match(/application\/ld\+json">(.+?)<\/script>/)[1]);
      assert.equal(graph["@graph"][0].image, host + image);
      const alt = html.match(/property="og:image:alt" content="([^"]+)"/)[1];
      assert(alt.includes(language ? "600 ml" : "600 毫升"));
      assert(html.includes('name="twitter:image:alt" content="' + alt + '"'));
    }
    assert(html.includes('property="og:image" content="' + host + image + '"'));
    assert(existsSync("dist" + image));
    const ids = [...html.matchAll(/\sid="([^"]+)"/g)].map((m) => m[1]);
    assert.equal(ids.length, new Set(ids).size, page + " duplicate IDs");
  }
}
console.log("Bilingual sample links and social previews verified");
