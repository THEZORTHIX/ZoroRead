# ZoroRead

[![Latest Release](https://img.shields.io/github/v/release/THEZORTHIX/ZoroRead?color=f2b66d&label=Download%20APK)](https://github.com/THEZORTHIX/ZoroRead/releases/latest)

An Android book reader with a free auto-updating library, local PDF/EPUB/TXT uploads, built-in reading music, read-along buddy rooms, and social profiles. Made with love by **Ayush (@I914900HX)**.

## Download
Grab the latest signed APK (~1.9 MB) from **[Releases](https://github.com/THEZORTHIX/ZoroRead/releases/latest)**. Future updates install directly inside the app via **Settings → Check for Updates**.

## Features (v1.0.0)
- **Local Book Uploads**: Import your own `.pdf`, `.epub`, or `.txt` files for permanent offline reading.
- **EPUB / TXT Reader**: Night, Sepia, Paper, and AMOLED themes, font size & line spacing, Serif/Sans toggle, chapters TOC, bookmarks, **quote highlights & notes**, **shareable PNG quote cards**, **tap-to-define dictionary**, **in-book search**, and **Read Aloud (TTS)** with speed & sleep timer.
- **PDF Reader**: **Single Page** (swipe left/right), **Two-Page Spread**, and **Continuous Scroll** modes, Original/Night/Sepia color filters, LRU page caching, edge-tap turns, jump-to-page, rotate landscape, keep-screen-on, and **page notes + PNG quote cards**.
- **Free Library**: Fast **Open Library + Project Gutenberg** search (live as you type), topic chips, **EPUB / PDF / Free Only** format filters, and **Relevance / Popular / A–Z / Newest / Oldest** sorting.
- **Reading Music & Local MP3**: 8 synthesized polyphonic ambient tracks (*Midnight Piano, Cozy Lo-Fi, Celestial Harp, Warm Strings, Singing Bowl, Music Box, Sleep Drone, Window Rain*) plus **local MP3 playback** with Play/Pause/Stop controls.
- **Book Chat Rooms & Buddy Sync**: General Lounge, per-book rooms, private invite-code rooms, ephemeral auto-delete rooms, saved local chat timelines, spoiler blur tags, replies, **Read-Along Buddy Sync**, and **synced room reading music**.
- **Social Profiles & Temporary Book Drops**: `@handle` profiles, private account follow requests, 1-on-1 DMs, activity bell, and **temporary PDF/EPUB drops** that auto-delete from the server once downloaded.
- **Backup & Security**: Google Drive / file JSON backup, **AES-256-GCM password-encrypted** cloud backups, optional Supabase Auth, `banned_users` enforcement, and **6 app themes**.

## Project Structure
- **`:app`** — Jetpack Compose Android app (Room, Ktor, Coil 3, native `PdfRenderer`, pure-Kotlin EPUB parser, PCM audio engine)
- **`:catalog`** — Pure Kotlin client for Open Library and Project Gutenberg (Gutendex)
- **`supabase/`** — SQL schemas for chat rooms, social profiles, strict RLS upgrade, and temporary `book-drops` storage
- **`chat-server/`** — Optional self-hosted Python FastAPI WebSocket alternative

## Credits
Built by **Ayush (@I914900HX)** — reach out on Telegram if you run into any issue!
