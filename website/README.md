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


## After an Android release

Run `npm run check-release` to compare the version, APK size and SHA-256 in `download.mjs` with the latest public GitHub release. A mismatch is a signal to review the installer links. Download both the GitHub and Gitee files, compare their SHA-256 hashes and check the signing certificate against the release notes before updating the metadata, compatibility text and upgrade instructions. Add the release to the bilingual changelog and rebuild. The check does not publish anything.
