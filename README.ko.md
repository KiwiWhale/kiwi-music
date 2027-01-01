<p align="center">
  <img src="assets/banner.png" alt="Kiwi Music" width="100%">
</p>

<p align="center">
  <img src="https://img.shields.io/badge/Kotlin-2.5-9BD33F?style=flat-square&labelColor=12343B" alt="Kotlin 2.5">
  <img src="https://img.shields.io/badge/kiwi-3.2.0-9BD33F?style=flat-square&labelColor=12343B" alt="kiwi 3.2.0">
  <img src="https://img.shields.io/badge/Lavalink-4.2.2-9BD33F?style=flat-square&labelColor=12343B" alt="Lavalink 4.2.2">
  <img src="https://img.shields.io/badge/license-Apache--2.0-9BD33F?style=flat-square&labelColor=12343B" alt="license Apache-2.0">
</p>

<p align="center"><a href="https://github.com/KiwiWhale/kiwi">kiwi</a>와 <a href="https://lavalink.dev">Lavalink</a>로 만든 디스코드 음악 봇.<br><b>제목을 보내면, 가사가 노래를 따라갑니다.</b></p>

<p align="center">
  <a href="#빠른-시작"><b>빠른 시작</b></a> &nbsp;&nbsp;
  <a href="#둘러보기"><b>둘러보기</b></a> &nbsp;&nbsp;
  <a href="#명령어"><b>명령어</b></a> &nbsp;&nbsp;
  <a href="#환경-변수"><b>환경 변수</b></a> &nbsp;&nbsp;
  <a href="README.md"><b>English</b></a>
</p>

<p align="center"><sub>Kotlin 2.5 · Java 21+ · Components V2 · Apache-2.0</sub></p>

<p align="center">
  <img src="assets/player-preview.svg" alt="표지, 가사, 진행바와 버튼 두 줄로 된 플레이어" width="560">
</p>

<p align="center"><sub>곡이 재생될 때의 플레이어입니다. 지금 부르는 줄이 강조되고, 버튼은 그림 바로 아래에 있습니다. (실제 캡처가 아닌 예시 그림)</sub></p>

- **플레이어는 그림 한 장.** 표지, 지금 가사, 진행 상황이 담기고 그 아래에 버튼이 있습니다.
- **신청곡 전용 채널.** 제목만 적으면 재생됩니다.
- **한국 곡도 잘 찾기.** 영상 제목을 정리하고 여러 이름으로 검색합니다.
- **사람이 나가면 봇도 나감.** 음성 채널에 아무도 없으면 남지 않습니다.

## 기능

| 영역 | 내용 |
|---|---|
| **재생** | 유튜브, 사운드클라우드, Spotify와 Apple Music 링크, 검색 자동 완성 |
| **대기열** | 추가, 삭제, 순서 변경, 셔플, 한 곡 또는 전체 반복 |
| **플레이어** | 직접 그린 이미지, 아이콘 버튼, 볼륨 입력 창, 일시정지 색 |
| **가사** | 줄 단위 표시, 전체 보기, 싱크 조절, 여러 출처 |
| **채널** | 패널이 고정된 신청곡 채널 |
| **실행** | Docker Compose 또는 Gradle, 시작할 때 프로필 설정 |

## 제목에서 가사까지

신청곡은 봇을 한 번 거친 뒤 두 갈래로 나뉩니다. 한쪽은 소리를 재생하고, 다른 쪽은 가사를 찾습니다.

<p align="center">
  <img src="assets/flow.svg" alt="/play를 받은 Kiwi Music이 Lavalink로 재생하고 가사 출처에서 가사를 가져오는 흐름" width="100%">
</p>

1. `/play`에 제목이나 링크를 적거나, 전용 채널에 그대로 보냅니다.
2. 봇이 대기열에 곡을 넣고 Lavalink를 통해 음성 채널에 재생합니다.
3. 동시에 가사 출처에서 줄별 시간이 있는 가사를 찾습니다.
4. 곡이 진행되면 플레이어를 다시 그려, 강조된 줄이 노래를 따라갑니다.

## 빠른 시작

Docker와 디스코드 봇 토큰이 필요합니다. 봇을 Docker 밖에서 실행하려면 Java 21 이상도 필요합니다.

**1.** 봇을 만들고 `.env`를 채웁니다.

[개발자 포털](https://discord.com/developers/applications)에서 다음을 합니다.

1. 애플리케이션을 만들고 봇 토큰을 복사합니다.
2. **Bot** 탭에서 **Message Content Intent**를 켭니다. 꺼져 있으면 봇이 접속하지 못합니다.

로그에 나오는 초대 링크는 채널 보기, 메시지 보내기, 링크 첨부, 파일 첨부, 메시지 기록 보기, 연결, 말하기 권한을 요청합니다. `/channel setup`에는 채널 관리와 메시지 관리 권한도 필요합니다.

`.env.example`을 `.env`로 복사하고 최소한 아래 두 값을 채웁니다.

```
DISCORD_TOKEN=봇 토큰
KIWI_LAVALINK_PASSWORD=긴 비밀번호 아무거나
```

**2.** 실행합니다.

전부 Docker로 실행:

```bash
docker compose up -d --build
```

개발할 때는 서버만 Docker로 띄우고 봇은 Gradle로 실행:

```bash
docker compose up -d yt-cipher lavalink
./gradlew run
```

두 가지를 동시에 켜지 마세요. 같은 토큰의 봇 두 개가 서로 응답합니다.

**3.** 로그에 나온 초대 링크를 연 뒤 서버에서 `/channel setup`을 입력합니다.

> [!NOTE]
> `.env`는 git에 올리지 마세요. 봇은 명령어 목록을 교체하며, `MUSIC_APPLY_PROFILE=false`가 아니면 프로필도 덮어씁니다.

## 둘러보기

### 플레이어

표지, 곡 정보, 가사, 진행바를 이미지 한 장으로 그려 버튼과 함께 보냅니다. 지금 부르는 줄은 크고 색이 있으며, 앞뒤 줄은 흐리게 표시됩니다. 긴 줄은 두 줄로 나뉩니다. 배경색은 표지를 따라가고, 일시정지하면 강조색이 주황색으로 바뀝니다.

가사 줄이나 재생 상태가 바뀌면 다시 그리며, 간격은 최소 1.5초입니다. 재생 중에는 5초마다 갱신합니다.

| 버튼 | 동작 |
|---|---|
| 반복 | 끔, 한 곡, 전체 |
| 이전 | 현재 곡을 처음부터 |
| 일시정지 / 재생 | 멈추거나 이어서 재생 |
| 다음 | 현재 곡 건너뛰기 |
| 셔플 | 대기열 섞기 |
| 추가 | 제목이나 링크를 적는 창 열기 |
| 대기열 | 대기열 보기 |
| 가사 | 전체 가사 보기 |
| 볼륨 | 0에서 150까지 조절 |
| 정지 | 정지하고 대기열 비우기 |

재생 조작은 봇과 같은 음성 채널에 있을 때만 할 수 있습니다.

### 전용 채널

`/channel setup`을 입력하면 패널이 고정된 채널이 만들어집니다. 그 채널에 보낸 메시지는 신청곡으로 처리한 뒤 지웁니다. 재생 중인 곡이 없으면 배너와 곡 추가 버튼이 보입니다.

전용 채널이 아닌 곳에서는 곡을 신청한 채널에 플레이어를 띄우고, 재생이 끝나면 지웁니다.

### 가사 찾기

`가수 - 제목 (Official Audio)` 같은 영상 제목에서 곡명과 가수를 먼저 뽑아냅니다. 제목에 적힌 이름을 모두 시도하므로, 영어 이름이 함께 적힌 한국 가수는 두 이름 모두로 찾습니다.

LRCLIB, Unison, SimpMusic, Better Lyrics, LyricsPlus, NetEase 순서로 물어보고, 줄별 시간 정보가 있는 첫 결과를 사용합니다. 꺼 둔 곳은 건너뜁니다. 시간 정보가 없는 가사만 있으면 가사 버튼으로 볼 수 있습니다.

싱크가 어긋나면 `/lyrics sync`로 맞춥니다. 양수를 넣으면 가사가 앞당겨집니다.

### 퇴장

음성 채널에 사람이 없으면 바로 나갑니다. 다른 봇은 사람으로 세지 않습니다. 대기열이 빈 채로 5분이 지나도 나갑니다.

### 제한

대기열은 500곡까지이며, 재생목록은 한 번에 100곡까지 가져옵니다.

## 명령어

| 명령어 | 설명 |
|---|---|
| `/play <제목 또는 링크>` | 재생하거나 대기열에 추가 |
| `/pause`, `/skip`, `/stop`, `/leave` | 재생 조작 |
| `/now` | 플레이어 다시 띄우기 |
| `/volume`, `/loop`, `/seek` | 볼륨, 반복, 위치 이동 |
| `/queue list`, `remove`, `move`, `shuffle`, `clear` | 대기열 관리 |
| `/lyrics show`, `/lyrics sync` | 전체 가사, 싱크 조절 |
| `/channel setup`, `/channel remove` | 전용 채널 |
| `/help`, `/about` | 사용법, 정보 |

## 환경 변수

| 이름 | 기본값 | 설명 |
|---|---|---|
| `DISCORD_DEV_GUILD` | 비어 있음 | 개발용 서버 ID |
| `MUSIC_SIMP_MUSIC` | `true` | SimpMusic 가사 |
| `MUSIC_NET_EASE` | `true` | NetEase 가사 |
| `MUSIC_BETTER_LYRICS` | `false` | Better Lyrics. 키는 `MUSIC_BETTER_LYRICS_KEY` |
| `MUSIC_LYRICS_PLUS_URL` | 비어 있음 | LyricsPlus 서버 주소 |
| `MUSIC_KURL_URL` | 공개 서버 | 링크 변환 서비스. 키는 `MUSIC_KURL_KEY` |
| `MUSIC_APPLY_PROFILE` | `true` | 시작할 때 봇 소개, 아바타, 배너 적용 |

`MUSIC_APPLY_PROFILE`은 기존 프로필을 덮어씁니다. 유지하려면 `false`로 두세요.

## 가사 출처

기본으로 [LRCLIB](https://lrclib.net), [Unison](https://unison.betterlyrics.org), [SimpMusic](https://lyrics.simpmusic.org), [NetEase Cloud Music](https://music.163.com)을 사용합니다.
[Better Lyrics](https://github.com/better-lyrics/api)와 [LyricsPlus](https://github.com/ibratabian17/LyricsPlus)는 꺼져 있습니다.

- Unison은 출처 표기를 지워서는 안 됩니다. 상업적으로 쓰려면 별도 라이선스가 필요할 수 있습니다.
- NetEase는 비공식 API라서 언제든 막힐 수 있습니다.
- Better Lyrics와 LyricsPlus는 상업 서비스에서 모은 가사를 제공합니다. 켜기 전에 이용 조건을 확인하세요.

사용할 서비스는 [Mochy Music](https://github.com/realidkroo/Mochy-Music)을 참고했습니다. 코드는 가져오지 않았습니다.

## 프로젝트 구조

```
src/main/kotlin/io/github/kiwiwhale/kiwimusic
├── command/     슬래시 명령어
├── component/   버튼과 입력 창
├── player/      세션, 재생 요청, 권한, 퇴장
├── panel/       플레이어 이미지, 아이콘, 대기 화면
├── card/        대기열, 가사, 도움말
├── channel/     전용 채널
├── profile/     봇 프로필
├── lyrics/      가사 출처와 형식
├── link/        다른 서비스 링크
├── config/      설정
└── util/
```

`docker-compose.yml`은 서비스 세 개를 실행합니다. 봇, 음원을 재생하는 Lavalink, 유튜브 서명 스크립트를 대신 풀어 주는 yt-cipher입니다. Lavalink에는 같은 컴퓨터에서만 접속할 수 있습니다.

## 문제 해결

| 증상 | 확인할 것 |
|---|---|
| 봇이 접속하지 않음 | Message Content Intent와 `DISCORD_TOKEN` |
| 음악 서버에 연결할 수 없다는 안내 | `docker compose ps`, Lavalink를 켠 뒤 `.env`의 비밀번호를 바꾸지 않았는지 |
| 버튼을 누르면 오류 | 봇이 하나만 실행 중인지 |
| 플레이어의 한글이 네모로 보임 | 봇이 도는 곳에 한글 글꼴이 있는지. Docker 이미지에는 포함되어 있음 |
| 가사가 안 나오는 곡 | `[가사]`로 시작하는 로그에 검색한 이름이 나옴 |

유튜브 재생이 안 되면 `lavalink/application.yml`의 youtube-source 버전을 올리고 서명 해석 서버를 최신으로 받으세요.

```bash
docker compose pull yt-cipher
docker compose up -d --force-recreate yt-cipher lavalink
```

## 주의

유튜브 음원 재생은 [유튜브 서비스 약관](https://www.youtube.com/t/terms)에 어긋날 수 있습니다.
가사의 저작권은 원 권리자에게 있습니다.

<p align="center">
  <a href="LICENSE">Apache License 2.0</a><br>
  <sub>Discord, YouTube와 관련이 없는 프로젝트입니다.</sub>
</p>
