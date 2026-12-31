# ZoroRead

[![Latest Release](https://img.shields.io/github/v/release/THEZORTHIX/ZoroRead?color=f2b66d&label=Download%20APK)](https://github.com/THEZORTHIX/ZoroRead/releases/latest)

Android book reader built by Ayush (@I914900HX). Read local PDFs/EPUBs/TXTs, grab free classics, listen to ambient tracks while reading, and chat or read along with friends.

## Download
Grab the latest APK (~2 MB) from [Releases](https://github.com/THEZORTHIX/ZoroRead/releases/latest). Updates after v0.4.0 install right inside the app (**Settings → Check for Updates**).

## What's in it
- **Local books**: Import your own `.pdf`, `.epub`, or `.txt` files offline.
- **EPUB / TXT reader**: Night, Sepia, Paper, and AMOLED themes, font size, line spacing, margins, justified text toggle, Serif/Sans, bedtime dimmer + warm tint, chapter ETA, TOC, bookmarks, highlights/notes, PNG quote cards, tap-to-define dictionary, search, and Read Aloud (TTS) with speed & timer.
- **PDF reader**: Single page swipe, two-page spread, and vertical scroll, Original/Night/Sepia filters, bedtime dimmer + warm tint, pinch-to-zoom, edge-tap turns, jump-to-page, rotate, keep-screen-on, page notes, and quote cards.
- **Free catalog**: Live search via Open Library + Project Gutenberg, topic chips, format filters, and sorting.
- **Reading audio**: 8 built-in synth ambient tracks + local MP3 playback, sleep timer, pause/stop controls, and auto-ducking while TTS speaks.
- **Book rooms & read-along**: General lounge, book rooms, private invite-code rooms, auto-delete rooms, saved timelines, spoiler tags, replies, emoji reactions, unread badges, shared reading spots, and synced room music.
- **Profiles, alerts & book drops**: `@handle` profiles, follow requests, DMs, activity bell, background notifications (DMs, requests, drops), and temporary PDF/EPUB transfers that delete from the server once downloaded.
- **Backups & extras**: Full JSON export/restore and AES-256 encrypted cloud backups (progress, bookmarks, highlights, stats, prefs), optional Supabase Auth, 6 themes, shareable Reading Wrapped card, and a cache/storage manager.

## Layout
- `:app` — Jetpack Compose app (Room, Ktor, Coil 3, `PdfRenderer`, EPUB parser, PCM audio engine)
- `:catalog` — Open Library + Gutendex client
- `supabase/` — SQL schemas for chat, profiles, RLS upgrade, and `book-drops` storage
- `chat-server/` — Optional FastAPI WebSocket server

## Contact
Built by Ayush (`@I914900HX`). Message on Telegram if something breaks.
