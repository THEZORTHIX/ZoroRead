import json
import os
import sqlite3
import time
import uuid
from collections import defaultdict
from typing import Dict, List

from fastapi import FastAPI, Query, WebSocket, WebSocketDisconnect
from fastapi.middleware.cors import CORSMiddleware

DB_PATH = os.environ.get("CHAT_DB_PATH", "zororead_chat.db")
HISTORY_LIMIT = 200
RATE_LIMIT_SECONDS = 0.8

app = FastAPI(title="ZoroRead Chat Server")
app.add_middleware(
    CORSMiddleware,
    allow_origins=["*"],
    allow_methods=["*"],
    allow_headers=["*"],
)


def init_db() -> None:
    with sqlite3.connect(DB_PATH) as conn:
        conn.execute(
            """
            CREATE TABLE IF NOT EXISTS messages (
                id TEXT PRIMARY KEY,
                room_id TEXT NOT NULL,
                room_title TEXT NOT NULL,
                author TEXT NOT NULL,
                text TEXT NOT NULL,
                is_spoiler INTEGER NOT NULL DEFAULT 0,
                reply_to_id TEXT,
                reply_preview TEXT,
                created_at INTEGER NOT NULL
            )
            """
        )
        conn.execute(
            "CREATE INDEX IF NOT EXISTS idx_messages_room ON messages(room_id, created_at)"
        )
        conn.execute(
            """
            CREATE TABLE IF NOT EXISTS reports (
                id TEXT PRIMARY KEY,
                room_id TEXT NOT NULL,
                message_id TEXT NOT NULL,
                reason TEXT,
                reporter TEXT,
                created_at INTEGER NOT NULL
            )
            """
        )
        conn.commit()


def save_message(msg: dict) -> None:
    with sqlite3.connect(DB_PATH) as conn:
        conn.execute(
            """
            INSERT OR REPLACE INTO messages
            (id, room_id, room_title, author, text, is_spoiler, reply_to_id, reply_preview, created_at)
            VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?)
            """,
            (
                msg["id"],
                msg["roomId"],
                msg["roomTitle"],
                msg["author"],
                msg["text"],
                1 if msg.get("isSpoiler") else 0,
                msg.get("replyToId"),
                msg.get("replyPreview"),
                msg["createdAt"],
            ),
        )
        conn.commit()


def load_recent(room_id: str) -> List[dict]:
    with sqlite3.connect(DB_PATH) as conn:
        rows = conn.execute(
            """
            SELECT id, room_id, room_title, author, text, is_spoiler, reply_to_id, reply_preview, created_at
            FROM messages
            WHERE room_id = ?
            ORDER BY created_at DESC
            LIMIT ?
            """,
            (room_id, HISTORY_LIMIT),
        ).fetchall()
    rows.reverse()
    return [
        {
            "type": "message",
            "id": r[0],
            "roomId": r[1],
            "roomTitle": r[2],
            "author": r[3],
            "text": r[4],
            "isSpoiler": bool(r[5]),
            "replyToId": r[6],
            "replyPreview": r[7],
            "createdAt": r[8],
        }
        for r in rows
    ]


def save_report(room_id: str, message_id: str, reason: str, reporter: str) -> None:
    with sqlite3.connect(DB_PATH) as conn:
        conn.execute(
            "INSERT INTO reports (id, room_id, message_id, reason, reporter, created_at) VALUES (?, ?, ?, ?, ?, ?)",
            (str(uuid.uuid4()), room_id, message_id, reason, reporter, int(time.time() * 1000)),
        )
        conn.commit()


init_db()
rooms: Dict[str, List[WebSocket]] = defaultdict(list)
last_sent: Dict[str, float] = {}


@app.get("/health")
def health():
    return {"status": "ok", "active_rooms": len(rooms)}


@app.get("/rooms")
def list_rooms():
    with sqlite3.connect(DB_PATH) as conn:
        rows = conn.execute(
            """
            SELECT room_id, MAX(room_title), COUNT(*), MAX(created_at)
            FROM messages
            GROUP BY room_id
            ORDER BY MAX(created_at) DESC
            LIMIT 50
            """
        ).fetchall()
    return [
        {"roomId": r[0], "roomTitle": r[1], "messageCount": r[2], "lastAt": r[3]}
        for r in rows
    ]


@app.websocket("/ws/room/{room_id}")
async def room_ws(
    websocket: WebSocket,
    room_id: str,
    user: str = Query(default="Reader"),
    title: str = Query(default=""),
):
    await websocket.accept()
    safe_room = "".join(c for c in room_id.lower() if c.isalnum() or c in "-_")[:64] or "general-book-lounge"
    safe_user = (user.strip() or "Reader")[:24]
    safe_title = (title.strip() or safe_room)[:80]

    rooms[safe_room].append(websocket)

    # Send recent history so new joiners see the conversation
    for hist in load_recent(safe_room):
        await websocket.send_text(json.dumps(hist))

    try:
        while True:
            raw = await websocket.receive_text()
            data = json.loads(raw)
            msg_type = data.get("type", "message")

            if msg_type == "report":
                target_id = str(data.get("targetMessageId", ""))
                reason = str(data.get("reason", "user_report"))[:120]
                if target_id:
                    save_report(safe_room, target_id, reason, safe_user)
                continue

            if msg_type != "message":
                continue

            # Simple anti-spam rate limit (does not censor opinions)
            now = time.monotonic()
            sender_key = f"{safe_room}:{safe_user}"
            if now - last_sent.get(sender_key, 0.0) < RATE_LIMIT_SECONDS:
                continue
            last_sent[sender_key] = now

            text = str(data.get("text", "")).strip()[:2000]
            if not text:
                continue

            msg = {
                "type": "message",
                "id": str(data.get("id") or uuid.uuid4()),
                "roomId": safe_room,
                "roomTitle": str(data.get("roomTitle") or safe_title)[:80],
                "author": safe_user,
                "text": text,
                "isSpoiler": bool(data.get("isSpoiler", False)),
                "replyToId": data.get("replyToId"),
                "replyPreview": str(data.get("replyPreview"))[:90] if data.get("replyPreview") else None,
                "createdAt": int(data.get("createdAt") or time.time() * 1000),
            }
            save_message(msg)
            encoded = json.dumps(msg)

            stale = []
            for peer in rooms[safe_room]:
                try:
                    await peer.send_text(encoded)
                except Exception:
                    stale.append(peer)
            for s in stale:
                if s in rooms[safe_room]:
                    rooms[safe_room].remove(s)
    except WebSocketDisconnect:
        pass
    finally:
        if websocket in rooms[safe_room]:
            rooms[safe_room].remove(websocket)
        if not rooms[safe_room]:
            rooms.pop(safe_room, None)
