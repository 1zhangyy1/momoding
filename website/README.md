# Momoding website

The [Chinese](https://momoding.pages.dev/) and [English](https://momoding.pages.dev/en/) sites are static HTML. They share the [GitHub guides](../docs/guides) and [screenshots](../docs/assets). The 12-second silent clip shows the Kyoto packing list on an Android 15 emulator running the 1.0.15 development build. Interactive widgets shipped in 1.0.16.

## Local preview

Run these commands in this directory with Node.js 20 or later and the WebP encoder `cwebp` on PATH (on macOS, `brew install webp`). The build encodes small web versions of the screenshots without modifying the originals.

```sh
npm ci --ignore-scripts
npm run build
npm test
python3 -m http.server 8080 --directory dist --bind 127.0.0.1
```

Edit the matching Chinese and English Markdown files for guide text. Keep the title and navigation in the first four lines. The generator supplies the web title and navigation, rewrites links and outputs the sitemap. Review both languages, links, video playback and mobile layouts in a browser.

## Deployment

Cloudflare Pages serves the contents of `dist` through Direct Upload. A Git push alone does not deploy the site. Maintainers can publish a verified build from this directory with `wrangler pages deploy dist --project-name momoding --branch main`. The verification file for IndexNow is intentionally public. Notify IndexNow only for new or substantially changed URLs after they are live.


For a substantial change to content, structured data or links, update only the affected paths in `lastModified` in `build.mjs` using the actual publication date (YYYY-MM-DD). Keep the dates on unrelated pages unchanged, including translations whose content did not change. A rebuild, cosmetic change or sitemap-only deployment does not reset dates. Check the generated sitemap diff before deploying. See [Google’s sitemap guidance](https://developers.google.com/search/docs/crawling-indexing/sitemaps/build-sitemap).

## After an Android release

Run `npm run check-release` to compare the version, APK size and SHA-256 in `download.mjs` with the latest public GitHub release. A mismatch is a signal to review the installer links. Download both the GitHub and Gitee files, compare their SHA-256 hashes and check the signing certificate against the release notes before updating the metadata, compatibility text and upgrade instructions. Add the release to the bilingual changelog and rebuild. The check does not publish anything.

## Browser checks before publishing

After dependency changes run `npm ci --ignore-scripts` in this directory. The QR codes are generated locally at build time from the localized installation URLs. No QR service, model or telemetry endpoint is used. The localized share cards show the website simulations. For the mini app guide, verify that both social previews and the article image use the water tracker with two glasses totaling 600 ml (350 ml plus 250 ml). The other pages keep the packing list preview. The APK and Android recording are independent of these examples.

- Open the two README demo links in each language. On a narrow phone and desktop, check the transit card in the widget, then the camera in the mini app. Both counters should show 3/3. Uncheck the passport with the keyboard and verify both counters change to 2/3. Reload to reset.
- On the water page add two glasses and undo one. Check for one glass and 350 ml. Switch to 250 ml. The existing total must stay at 350 ml. Add one glass to reach 600 ml and undo it to return to 350 ml. Follow the link to the second prompt and copy it. Check the copy buttons, including the fallback with clipboard access blocked. Scan each desktop download QR and check the language and destination.
- Verify the Android clip plays and closes with Escape. Check the menu, links, checksum details, text wrapping, screen reader labels, keyboard focus and a no-JavaScript visit. Include widths on both sides of tablet breakpoints. Inspect screenshots in both languages.
- Compare the live sitemap, robots.txt and HTML with dist after deploying. Follow the GitHub links through to the demos. Keep existing canonical URLs and never submit unchanged pages just to refresh search results.

## Recording and discovery

The two localized `/android-widget-demo/` pages share a single MP4 and its original publication date. Keep the inline player, poster, VideoObject and video sitemap entry consistent when replacing the clip. Check 0, 3, 8 and 11 seconds using the keyboard and touch. Pause at a step, copy the link and open it in a new tab. For example, `#widget` should open paused at 8 seconds, even on hosts that ignore byte ranges. The first visit without a fragment should load the poster without fetching the MP4. Test the HTML links to the playable checklist and prompt in both languages.
