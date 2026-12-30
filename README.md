<p align="center">
  <img src="assets/banner.png" alt="Kiwi Music" width="100%">
</p>

<p align="center">
  <img src="https://img.shields.io/badge/Kotlin-2.5-9BD33F?style=flat-square&labelColor=12343B" alt="Kotlin 2.5">
  <img src="https://img.shields.io/badge/kiwi-3.1.0-9BD33F?style=flat-square&labelColor=12343B" alt="kiwi 3.1.0">
  <img src="https://img.shields.io/badge/Lavalink-4.2.2-9BD33F?style=flat-square&labelColor=12343B" alt="Lavalink 4.2.2">
  <img src="https://img.shields.io/badge/license-Apache--2.0-9BD33F?style=flat-square&labelColor=12343B" alt="license Apache-2.0">
</p>

<p align="center">A Discord music bot built on <a href="https://github.com/KiwiWhale/kiwi">kiwi</a> and <a href="https://lavalink.dev">Lavalink</a>.<br><b>You send a title. The lyrics follow the song.</b></p>

<p align="center">
  <a href="#quick-start"><b>Quick start</b></a> &nbsp;&nbsp;
  <a href="#tour"><b>Tour</b></a> &nbsp;&nbsp;
  <a href="#commands"><b>Commands</b></a> &nbsp;&nbsp;
  <a href="#configuration"><b>Configuration</b></a> &nbsp;&nbsp;
  <a href="README.ko.md"><b>한국어</b></a>
</p>

<p align="center"><sub>Kotlin 2.5 · Java 21+ · Components V2 · Apache-2.0</sub></p>

<p align="center">
  <img src="assets/player-preview.svg" alt="The player: cover, lyrics and progress bar with two rows of buttons" width="560">
</p>

<p align="center"><sub>The player while a song plays. The line being sung is highlighted, and the buttons sit right under the picture. (Illustration, not a screenshot.)</sub></p>

- **One picture, one player.** Cover, current lyric line and progress, with the buttons underneath.
- **A channel for requests.** Type a title there and it plays.
- **Finds Korean songs.** Video titles are cleaned up and several names are tried.
- **Leaves when you do.** No one in the voice channel, no bot.

The bot's messages are in Korean.

## Features

| Area | What you get |
|---|---|
| **Playback** | YouTube, SoundCloud, Spotify and Apple Music links, search autocomplete |
| **Queue** | add, remove, move, shuffle, repeat one or all |
| **Player** | drawn picture, icon buttons, volume form, pause color |
| **Lyrics** | line by line, full text, timing offset, several sources |
| **Channel** | request channel with a panel that stays |
| **Running** | Docker Compose or Gradle, profile set up at startup |

## From a title to lyrics

A request goes through the bot once, then splits in two. One side plays the sound, the other finds the words.

<p align="center">
  <img src="assets/flow.svg" alt="/play goes to Kiwi Music, which uses Lavalink for audio and lyrics sources for timed lines" width="100%">
</p>

1. You send a title or link with `/play`, or type it in the request channel.
2. The bot adds the track to the queue and asks Lavalink to stream it into your voice channel.
3. At the same time it asks the lyrics sources for timed lines.
4. The player is redrawn as the song moves, so the highlighted line follows the singer.

## Quick start

Docker and a Discord bot token. Java 21 or newer if you run the bot outside Docker.

**1.** Create the bot and fill in `.env`.

In the [Developer Portal](https://discord.com/developers/applications):

1. Create an application and copy the bot token.
2. Under **Bot**, turn on **Message Content Intent**. The bot cannot connect without it.

The invite link in the log asks for View Channels, Send Messages, Embed Links, Attach Files, Read Message History, Connect and Speak. `/channel setup` also needs Manage Channels and Manage Messages.

Then copy `.env.example` to `.env` and set at least these:

```
DISCORD_TOKEN=your token
KIWI_LAVALINK_PASSWORD=any long password
```

**2.** Start it.

Everything in Docker:

```bash
docker compose up -d --build
```

For development, run only the servers in Docker and the bot with Gradle:

```bash
docker compose up -d yt-cipher lavalink
./gradlew run
```

Do not run both bots at once. They share a token and will answer each other's requests.

**3.** Open the invite link printed in the log, then type `/channel setup` in your server.

> [!NOTE]
> Keep `.env` out of git. The bot replaces its command list and, unless `MUSIC_APPLY_PROFILE=false`, its profile.

## Tour

### The player

The bot draws the cover, song, lyrics and progress bar as one picture and sends it with the buttons. The current lyric line is large and colored, the lines before and after it are dim, and a long line wraps to two rows. The background takes its color from the cover, and the accent turns orange while paused.

The picture is redrawn when the lyric line or the player state changes, at most once every 1.5 seconds, and every 5 seconds while playing.

| Button | Action |
|---|---|
| Repeat | Off, current song, whole queue |
| Previous | Start the current song again |
| Pause / Play | Pause or resume |
| Next | Skip the current song |
| Shuffle | Shuffle the queue |
| 추가 (add) | Open a form to add a title or link |
| 대기열 (queue) | Show the queue |
| 가사 (lyrics) | Show the full lyrics |
| 볼륨 (volume) | Set the volume, 0 to 150 |
| 정지 (stop) | Stop and clear the queue |

Playback can be controlled only from the same voice channel as the bot.

### Request channel

`/channel setup` creates a channel with a panel that stays in place. A message sent there is treated as a request and then deleted. While nothing plays, the panel shows a banner and an add button.

Outside that channel, the player is posted where the song was requested and removed when playback ends.

### Lyrics lookup

Video titles such as `Artist - Title (Official Audio)` are first reduced to a title and an artist. Every name in the title is tried, so a Korean artist listed with an English name can be found under either.

Sources are asked in this order, and the first result with line timing is used: LRCLIB, Unison, SimpMusic, Better Lyrics, LyricsPlus, NetEase. Sources that are turned off are skipped. If only untimed lyrics exist, they are available from the lyrics button.

If the timing is off, adjust it with `/lyrics sync`. A positive number moves the lyrics earlier.

### Leaving

The bot leaves as soon as no person is left in its voice channel. Other bots do not count. It also leaves after five minutes with an empty queue.

### Limits

The queue holds 500 songs. Up to 100 songs are taken from a playlist at once.

## Commands

| Command | Description |
|---|---|
| `/play <title or link>` | Play a song or add it to the queue |
| `/pause`, `/skip`, `/stop`, `/leave` | Playback control |
| `/now` | Show the player again |
| `/volume`, `/loop`, `/seek` | Volume, repeat mode, position |
| `/queue list`, `remove`, `move`, `shuffle`, `clear` | Manage the queue |
| `/lyrics show`, `/lyrics sync` | Full lyrics, timing offset |
| `/channel setup`, `/channel remove` | Request channel |
| `/help`, `/about` | Help and information |

## Configuration

| Variable | Default | Description |
|---|---|---|
| `DISCORD_DEV_GUILD` | empty | Server ID for development |
| `MUSIC_SIMP_MUSIC` | `true` | SimpMusic lyrics |
| `MUSIC_NET_EASE` | `true` | NetEase lyrics |
| `MUSIC_BETTER_LYRICS` | `false` | Better Lyrics, optionally with `MUSIC_BETTER_LYRICS_KEY` |
| `MUSIC_LYRICS_PLUS_URL` | empty | Address of a LyricsPlus server |
| `MUSIC_KURL_URL` | public server | Link matching service, optionally with `MUSIC_KURL_KEY` |
| `MUSIC_APPLY_PROFILE` | `true` | Set the bot's description, avatar and banner at startup |

`MUSIC_APPLY_PROFILE` overwrites the existing profile. Set it to `false` to keep yours.

## Lyrics sources

[LRCLIB](https://lrclib.net), [Unison](https://unison.betterlyrics.org), [SimpMusic](https://lyrics.simpmusic.org) and [NetEase Cloud Music](https://music.163.com) are on by default.
[Better Lyrics](https://github.com/better-lyrics/api) and [LyricsPlus](https://github.com/ibratabian17/LyricsPlus) are off.

- Unison requires its credit to stay visible. Commercial use may need a separate license.
- NetEase is used through an unofficial API and may stop working.
- Better Lyrics and LyricsPlus serve lyrics gathered from commercial services. Check their terms before turning them on.

The choice of services follows [Mochy Music](https://github.com/realidkroo/Mochy-Music). No code is taken from it.

## Project layout

```
src/main/kotlin/io/github/kiwiwhale/kiwimusic
├── command/     slash commands
├── component/   buttons and forms
├── player/      sessions, requests, voice checks, leaving
├── panel/       player picture, icons, idle panel
├── card/        queue, lyrics and help messages
├── channel/     request channel
├── profile/     bot profile
├── lyrics/      sources and formats
├── link/        links from other services
├── config/      settings
└── util/
```

`docker-compose.yml` runs three services: the bot, Lavalink for audio, and yt-cipher, which solves YouTube's signature scripts for Lavalink. Lavalink is reachable only from the same computer.

## Troubleshooting

| Problem | What to check |
|---|---|
| The bot does not connect | Message Content Intent and `DISCORD_TOKEN` |
| "Cannot reach the music server" (음악 서버에 연결할 수 없어요) | `docker compose ps`, and that the password in `.env` has not changed since Lavalink started |
| Buttons answer with errors | Only one copy of the bot is running |
| Korean text shows as boxes in the player | A Korean font is installed where the bot runs; the Docker image includes one |
| A song has no lyrics | The log line starting with `[가사]` shows what was searched |

If YouTube playback fails, update the youtube-source version in `lavalink/application.yml` and pull the latest signature solver:

```bash
docker compose pull yt-cipher
docker compose up -d --force-recreate yt-cipher lavalink
```

## Notice

Playing audio from YouTube may break its [Terms of Service](https://www.youtube.com/t/terms).
Lyrics belong to their rights holders.

<p align="center">
  <a href="LICENSE">Apache License 2.0</a><br>
  <sub>Not affiliated with Discord or YouTube.</sub>
</p>
