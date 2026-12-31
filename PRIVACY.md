# Kiwi Music 개인정보 처리방침

시행일: 2026년 12월 31일

## 처리하는 정보

- **저장하는 정보**: 서버 ID, 전용 음악 채널 ID, 플레이어 메시지 ID. 전용 채널을 해제하거나 삭제하면 지워집니다.
- **서버 설정**: 자동 재생 사용 여부, 곡별 가사 싱크 값. 값을 끄거나 0으로 되돌리면 지워집니다.
- **이어 재생 정보**: 재시작 후 이어 틀기 위해 재생 중인 곡의 링크, 대기열, 신청자의 사용자 ID, 음성·텍스트 채널 ID, 재생 위치와 설정을 저장합니다. 재생이 끝나거나 봇이 나가면 지워지며, 30분이 지난 정보는 다시 틀지 않고 지웁니다.
- **메모리에만 두는 정보**: 음성 채널 접속자, 최근 재생 곡.
- **메시지 내용**: 전용 음악 채널에 보낸 메시지는 곡 검색에만 쓰고 채널에서 삭제합니다. 다른 채널의 메시지는 사용하지 않습니다.
- **로그**: 문제 해결을 위해 검색어, 링크, 곡 제목, 아티스트, 오류 내용이 서버 로그에 남습니다. 로그는 봇을 다시 설치하거나 서버에서 지울 때 삭제됩니다.
- **음성**: 음성을 녹음하거나 수집하지 않습니다.

## 외부로 보내는 정보

아래 서비스에는 곡을 찾는 데 필요한 검색어, 링크, 곡 제목, 아티스트, 곡 길이, 영상 ID만 보냅니다. 디스코드 사용자 ID와 서버 ID는 보내지 않습니다.

- 재생: YouTube, SoundCloud
- 링크 변환: Kurl, Odesli(song.link)
- 가사 싱크 보정: SponsorBlock(영상 ID만)
- 가사: LRCLIB, Unison, SimpMusic, NetEase Cloud Music(중국 서비스), 설정에 따라 Better Lyrics, LyricsPlus

정보를 판매하거나 광고에 사용하지 않습니다.

## 삭제 요청과 문의

디스코드 `mrjimin.`에게 요청해 주세요. 내용이 바뀌면 이 문서를 고치고 시행일을 갱신합니다.

---

# Kiwi Music Privacy Policy

Effective December 31, 2026

## What the bot handles

- **Stored**: server ID, music channel ID and player message ID. Removed when the music channel is unlinked or deleted.
- **Server settings**: whether autoplay is on, and lyric timing per song. Removed when turned off or set back to 0.
- **Resume data**: to continue after a restart, the links of the current and queued songs, requester user IDs, voice and text channel IDs, position and playback settings are stored. Removed when playback ends or the bot leaves; data older than 30 minutes is not replayed and is removed.
- **Kept in memory only**: who is in the voice channel and recently played songs.
- **Messages**: messages in the music channel are used only to search for songs and are then deleted from the channel. Messages elsewhere are not used.
- **Logs**: search terms, links, song titles, artists and errors are written to the server log for troubleshooting. They are removed when the bot is reinstalled or the logs are deleted from the server.
- **Audio**: nothing is recorded or collected.

## What is sent to other services

Only what is needed to find a song: search terms, links, title, artist, duration and video ID. Discord user and server IDs are not sent.

- Playback: YouTube, SoundCloud
- Link conversion: Kurl, Odesli (song.link)
- Lyric timing: SponsorBlock (video ID only)
- Lyrics: LRCLIB, Unison, SimpMusic, NetEase Cloud Music (a service in China), and Better Lyrics or LyricsPlus if enabled

Data is not sold or used for advertising.

## Requests and contact

Contact `mrjimin.` on Discord. Changes are published in this document with a new effective date.
