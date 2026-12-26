# ZoroRead

An Android book reader with an auto-updating free library, local PDF/EPUB/TXT uploads, and per-book discussion chat rooms. Built by **@I914900HX**.

## Modules
- **`:app`** — Jetpack Compose reader app (Room, Ktor WebSockets, Coil 3, native `PdfRenderer`, pure-Kotlin EPUB parser)
- **`:catalog`** — Pure Kotlin client for **Project Gutenberg (Gutendex)** (70,000+ free books) and **Open Library**
- **`chat-server/`** — Lightweight Python FastAPI WebSocket server with SQLite message history, spoiler tags, reply support, anti-spam rate limiting, and report storage (ready to deploy on Render/Railway free tier)

## Included Features (v0.1.0)
- **Local uploads**: Import your own `.pdf`, `.epub`, or `.txt` files into offline app storage.
- **EPUB / TXT reader**: Night, Sepia, Paper, and AMOLED themes, font size & line spacing sliders, Serif/Sans toggle, chapters TOC, bookmarks, and auto-saved progress.
- **PDF reader**: Pinch-to-zoom, page slider, night color-inversion filter, bookmarks, and auto-saved page progress.
- **Free auto-updating library**: Browse and search Project Gutenberg by topic or keyword and download EPUB/TXT straight into your offline shelf.
- **Book discussion rooms**: General Lounge + per-book chat rooms with spoiler blur toggle, replies, local block list, and spam/abuse reporting. Works in local mode immediately or live online once connected to `chat-server/`.

## Deploying the live chat server (free)
1. Push this repo to GitHub.
2. Create a new Web Service on **Render** (uses `render.yaml`) or **Railway** pointing at `chat-server/`.
3. Copy your deployed URL (e.g. `https://zororead-chat.onrender.com`) into **ZoroRead → Settings → Server URL** and enable **Connect Live Chat Server**.

Run locally for testing:
```bash
cd chat-server
pip install -r requirements.txt
uvicorn main:app --host 0.0.0.0 --port 8000
```
